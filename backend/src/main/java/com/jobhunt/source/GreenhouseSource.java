package com.jobhunt.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobhunt.model.Job;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Many companies host their careers page on Greenhouse, which has a public API (no key needed).
// It can only list ALL jobs of one company, so we download the list, keep it for an hour, and search it ourselves.
@Component
public class GreenhouseSource implements JobSource {

    private static final Logger log = LoggerFactory.getLogger(GreenhouseSource.class);
    private static final Duration KEEP = Duration.ofHours(1);
    private static final int MAX_RESULTS = 12;

    private record Board(Instant loadedAt, List<Job> jobs) {}

    private final RestClient http;
    private final String baseUrl;
    private final List<String> boards;
    private final Map<String, Board> cache = new ConcurrentHashMap<>();

    public GreenhouseSource(RestClient http, @Value("${app.greenhouse.base-url}") String baseUrl,
            @Value("${app.greenhouse.boards}") String boards) {
        this.http = http;
        this.baseUrl = baseUrl;
        this.boards = Arrays.stream(boards.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    @Override public String name() { return "Greenhouse"; }
    @Override public boolean enabled() { return !boards.isEmpty(); }

    @Override
    public List<Job> search(String query, String location) {
        List<String> words = Arrays.stream(query.toLowerCase(Locale.ROOT).split("[^a-z0-9+#.]+"))
                .filter(w -> w.length() > 1).toList();
        record Hit(Job job, int points) {}
        List<Hit> hits = new ArrayList<>();
        int failed = 0;
        for (String board : boards) {
            try {
                for (Job j : load(board)) {
                    boolean remote = j.getLocation() != null && j.getLocation().toLowerCase(Locale.ROOT).contains("remote");
                    if (!remote && !Locations.matches(j.getLocation(), location)) continue;
                    int points = points(j, words);
                    if (points > 0) hits.add(new Hit(j, points));
                }
            } catch (RestClientException e) {
                failed++; // e.g. the company left Greenhouse; the other boards still work
                log.warn("Greenhouse board '{}' failed: {}", board, e.getClass().getSimpleName());
            }
        }
        if (failed == boards.size()) throw new RestClientException("No Greenhouse board could be read");
        return hits.stream().sorted(Comparator.comparingInt(Hit::points).reversed())
                .limit(MAX_RESULTS).map(Hit::job).toList();
    }

    // A word in the title is worth more than in the description. At least one word must be in the title.
    static int points(Job j, List<String> words) {
        String title = j.getTitle().toLowerCase(Locale.ROOT);
        String text = j.getDescription().toLowerCase(Locale.ROOT);
        int inTitle = 0, inText = 0;
        for (String w : words) {
            if (title.contains(w)) inTitle++;
            if (text.contains(w)) inText++;
        }
        return inTitle == 0 ? 0 : inTitle * 3 + inText;
    }

    private List<Job> load(String board) {
        Board saved = cache.get(board);
        if (saved != null && saved.loadedAt().plus(KEEP).isAfter(Instant.now())) return saved.jobs();
        JsonNode body = http.get().uri(baseUrl + "/boards/{b}/jobs?content=true", board).retrieve().body(JsonNode.class);
        List<Job> jobs = new ArrayList<>();
        if (body != null) {
            for (JsonNode r : body.path("jobs")) {
                Job j = new Job();
                j.setSource(name());
                j.setExternalId(r.path("id").asText());
                j.setTitle(r.path("title").asText());
                j.setCompany(r.path("company_name").asText(Character.toUpperCase(board.charAt(0)) + board.substring(1)));
                j.setLocation(r.path("location").path("name").asText(null));
                j.setUrl(r.path("absolute_url").asText(null));
                j.setDescription(HtmlText.clean(r.path("content").asText()));
                j.setPostedAt(parse(r.path("first_published").asText(r.path("updated_at").asText())));
                jobs.add(j);
            }
        }
        cache.put(board, new Board(Instant.now(), jobs));
        return jobs;
    }

    private static Instant parse(String s) {
        try { return OffsetDateTime.parse(s).toInstant(); } catch (DateTimeParseException e) { return null; }
    }
}
