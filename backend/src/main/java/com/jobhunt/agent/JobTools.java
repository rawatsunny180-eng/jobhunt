package com.jobhunt.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.jobhunt.model.*;
import com.jobhunt.service.*;
import java.util.*;

// The only things the agent is able to do. Gemini asks for a tool by name; run() executes it and returns the result.
// One JobTools object is made per search, so it can remember which jobs this search has seen.
public class JobTools {

    static final int MAX_SEARCHES = 4; // JSearch's free plan has only 200 requests a month
    private static final int MAX_LISTED = 15, MAX_READ = 6, DESCRIPTION_CHARS = 3500;

    private final ObjectMapper json;
    private final JobSearchService search;
    private final RunStore store;
    private final SearchRun run;
    private final Map<Long, Job> seen = new HashMap<>(); // jobs returned by search_jobs
    private final Set<Long> read = new HashSet<>();      // jobs whose description was opened
    private final Set<Long> saved = new HashSet<>();
    private final Set<Long> known;                       // jobs the user already has from earlier searches
    private int searches;
    private String summary;                              // set by finish; ends the loop

    public JobTools(ObjectMapper json, JobSearchService search, RunStore store, SearchRun run) {
        this.json = json;
        this.search = search;
        this.store = store;
        this.run = run;
        this.known = store.knownJobIds(run.getUserId());
    }

    public boolean finished() { return summary != null; }
    public String summary() { return summary; }
    public int savedCount() { return saved.size(); }

    // Tells Gemini which tools exist and which inputs they take.
    static final String DECLARATIONS = """
        [{"name":"search_jobs",
          "description":"Search job sites. Use short queries of 1-3 words, such as 'java developer' or 'software engineer'. Returns jobs the user has not seen yet.",
          "parameters":{"type":"object","properties":{
            "query":{"type":"string"},
            "location":{"type":"string","description":"City name"}},
            "required":["query","location"]}},
         {"name":"read_jobs",
          "description":"Read the descriptions of up to 6 jobs found by search_jobs.",
          "parameters":{"type":"object","properties":{
            "job_ids":{"type":"array","items":{"type":"integer"}}},
            "required":["job_ids"]}},
         {"name":"save_matches",
          "description":"Save your analysis of jobs you have read. Send several at once.",
          "parameters":{"type":"object","properties":{
            "matches":{"type":"array","items":{"type":"object","properties":{
              "job_id":{"type":"integer"},
              "matched_skills":{"type":"array","items":{"type":"string"},"description":"Required skills that the candidate profile shows. Together with missing_skills, list every required technical skill from the 'Required' section, up to 12, not just the main ones. Technical skills only. Leave the list empty if there are none; never write 'None'."},
              "missing_skills":{"type":"array","items":{"type":"string"},"description":"Required skills that the candidate profile does not show. Together with matched_skills, list every required technical skill from the 'Required' section, up to 12, not just the main ones. Technical skills only. Leave the list empty if there are none; never write 'None'."},
              "min_years":{"type":"integer","description":"Least years of experience asked for, as a plain number. 0 for fresher or graduate roles. -1 if the posting does not say."},
              "level":{"type":"string","enum":["FRESHER","JUNIOR","MID","SENIOR"],"description":"How senior the role is, judged from the wording. For example 'strong experience' or 'mentor junior developers' means MID or SENIOR."},
              "location_fit":{"type":"string","enum":["MATCH","REMOTE","DIFFERENT","UNKNOWN"]},
              "reason":{"type":"string","description":"One or two plain sentences to the candidate, as 'you': why this fits and the main concern."}},
              "required":["job_id","matched_skills","missing_skills","min_years","level","location_fit","reason"]}}},
            "required":["matches"]}},
         {"name":"finish",
          "description":"End the search when you have saved good matches or there is nothing more to find.",
          "parameters":{"type":"object","properties":{
            "summary":{"type":"string","description":"Two or three plain sentences to the candidate: what you found and which missing skill comes up most."}},
            "required":["summary"]}}]
        """;

    // Bad input gives an "error" result instead of an exception, so Gemini can read it and correct itself.
    public ObjectNode run(String name, JsonNode args) {
        return switch (name) {
            case "search_jobs" -> searchJobs(args);
            case "read_jobs" -> readJobs(args);
            case "save_matches" -> saveMatches(args);
            case "finish" -> finish(args);
            default -> error("Unknown tool: " + name);
        };
    }

    private ObjectNode searchJobs(JsonNode args) {
        String query = args.path("query").asText("").trim();
        String location = args.path("location").asText("").trim();
        if (query.isEmpty()) return error("query is empty");
        if (location.isEmpty()) location = run.getLocation();
        if (++searches > MAX_SEARCHES) return error("Search limit reached. Save matches from the jobs you have, then finish.");

        JobSearchService.Result result = search.search(query, location, run.getMaxYears());
        ArrayNode list = json.createArrayNode();
        for (Job j : result.jobs()) {
            if (known.contains(j.getId()) || seen.containsKey(j.getId()) || list.size() == MAX_LISTED) continue;
            seen.put(j.getId(), j);
            list.addObject().put("job_id", j.getId()).put("title", j.getTitle())
                    .put("company", j.getCompany()).put("location", j.getLocation());
        }
        String note = result.failedSources().isEmpty() ? ""
                : " (no answer from " + String.join(", ", result.failedSources()) + ")";
        store.step(run.getId(), "Searched \"" + query + "\" in " + location + ": " + list.size() + " new jobs" + note);
        ObjectNode out = json.createObjectNode();
        out.set("jobs", list);
        if (list.isEmpty()) out.put("note", "Nothing new. Try a different or shorter query.");
        return out;
    }

    private ObjectNode readJobs(JsonNode args) {
        ArrayNode list = json.createArrayNode();
        List<String> names = new ArrayList<>();
        for (JsonNode n : args.path("job_ids")) {
            Job j = seen.get(n.asLong());
            if (j == null || names.size() == MAX_READ) continue;
            read.add(j.getId());
            names.add(j.getCompany() == null ? j.getTitle() : j.getCompany());
            String d = j.getDescription() == null ? "" : j.getDescription();
            list.addObject().put("job_id", j.getId()).put("title", j.getTitle()).put("location", j.getLocation())
                    .put("only_a_preview", j.isPartialDescription())
                    .put("description", d.length() > DESCRIPTION_CHARS ? d.substring(0, DESCRIPTION_CHARS) : d);
        }
        if (list.isEmpty()) return error("None of these ids came from search_jobs");
        store.step(run.getId(), "Reading " + names.size() + (names.size() == 1 ? " job: " : " jobs: ") + String.join(", ", names));
        ObjectNode out = json.createObjectNode();
        out.set("jobs", list);
        return out;
    }

    private ObjectNode saveMatches(JsonNode args) {
        int count = 0;
        ArrayNode problems = json.createArrayNode();
        for (JsonNode m : args.path("matches")) {
            long id = m.path("job_id").asLong();
            if (!read.contains(id)) { // also stops made-up job ids
                problems.add("Job " + id + ": read it with read_jobs first");
                continue;
            }
            List<String> have = skills(m.path("matched_skills"));
            List<String> missing = new ArrayList<>(skills(m.path("missing_skills")));
            missing.removeIf(s -> have.stream().anyMatch(s::equalsIgnoreCase));
            Integer years = years(m.path("min_years"));
            JobLevel level = level(m);
            var score = ScoreCalculator.score(have.size(), missing.size(), years, level, run.getMaxYears(), fit(m));
            store.saveMatch(run, seen.get(id), score, have, missing, years, level, m.path("reason").asText(""));
            saved.add(id);
            count++;
        }
        if (count > 0) store.step(run.getId(), "Scored " + count + (count == 1 ? " job" : " jobs"));
        ObjectNode out = json.createObjectNode().put("saved", count).put("total_saved", saved.size());
        if (!problems.isEmpty()) out.set("problems", problems);
        return out;
    }

    private ObjectNode finish(JsonNode args) {
        summary = args.path("summary").asText("").trim();
        return json.createObjectNode().put("ok", true);
    }

    // Gemini sometimes writes one of these instead of leaving the list empty. Counted as a skill, it would change the score.
    private static final Set<String> NOT_SKILLS = Set.of("", "none", "n/a", "na", "nil", "-");

    static List<String> skills(JsonNode array) {
        Map<String, String> unique = new LinkedHashMap<>(); // "java" and "Java" count once
        for (JsonNode n : array) {
            String s = n.asText("").trim();
            String key = s.toLowerCase(Locale.ROOT);
            if (!NOT_SKILLS.contains(key) && s.length() <= 60) unique.putIfAbsent(key, s);
        }
        return unique.values().stream().limit(15).toList();
    }

    // Gemini sometimes sends min_years as text ("5+", "3 years", "2-5") instead of a number.
    // Takes the first whole number; -1 ("not stated"), other negatives, and anything without a number give null.
    // Example: "2-5" -> 2, "5+" -> 5, -1 -> null, "not stated" -> null.
    static Integer years(JsonNode node) {
        Integer value = null;
        if (node.isNumber()) {
            value = node.asInt();
        } else if (node.isTextual()) {
            var found = java.util.regex.Pattern.compile("-?\\d+").matcher(node.asText()); // "-?" so "-1" stays -1
            if (found.find()) {
                try { value = Integer.parseInt(found.group()); } catch (NumberFormatException e) { return null; } // too long
            }
        }
        return value == null || value < 0 ? null : value;
    }

    private static LocationFit fit(JsonNode m) {
        try {
            return LocationFit.valueOf(m.path("location_fit").asText("UNKNOWN").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return LocationFit.UNKNOWN;
        }
    }

    // Missing or unknown level gives null, which the score treats as "not stated".
    private static JobLevel level(JsonNode m) {
        try {
            return JobLevel.valueOf(m.path("level").asText("").trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private ObjectNode error(String message) {
        return json.createObjectNode().put("error", message);
    }
}
