package com.jobhunt.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobhunt.model.Job;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// JSearch (OpenWeb Ninja): an official API over Google for Jobs, so links go to LinkedIn, Shine, company sites and more.
// The free plan has only 200 requests a month, so each search makes ONE request and the result is kept for an hour.
// The key goes in the x-api-key header, never in the URL, so URLs are safe to log (we still don't log them).
@Component
public class JSearchSource implements JobSource {

    private static final Duration KEEP = Duration.ofHours(1);
    // "₹6,00,000 - ₹9,00,000 a year": the text must show rupees AND a yearly amount before we trust the numbers.
    private static final Pattern RUPEES = Pattern.compile("\u20B9|\\binr\\b|\\brs\\.?\\s?\\d");
    private static final Pattern YEARLY = Pattern.compile("\\b(a year|per year|yearly|per annum|annual|annually)\\b|/\\s?(yr|year)\\b");

    private record Saved(Instant loadedAt, List<Job> jobs) {}

    private final RestClient http;
    private final String baseUrl, apiKey, country;
    private final Map<String, Saved> cache = new ConcurrentHashMap<>();

    public JSearchSource(RestClient http, @Value("${app.jsearch.base-url}") String baseUrl,
            @Value("${app.jsearch.api-key}") String apiKey, @Value("${app.jsearch.country}") String country) {
        this.http = http;
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.apiKey = apiKey;
        this.country = country;
    }

    @Override public String name() { return "JSearch"; }
    @Override public boolean enabled() { return !apiKey.isBlank(); }

    @Override
    public List<Job> search(String query, String location) {
        // JSearch has no separate place parameter: the place goes into the query text, e.g. "java developer in Bengaluru".
        String q = location == null || location.isBlank() ? query.trim() : query.trim() + " in " + location.trim();
        String key = q.toLowerCase(Locale.ROOT);
        Saved saved = cache.get(key);
        if (saved != null && saved.loadedAt().plus(KEEP).isAfter(Instant.now())) return saved.jobs();

        JsonNode body = http.get().uri(baseUrl + "/search-v2?query={q}&country={c}", q, country)
                .header("x-api-key", apiKey).retrieve().body(JsonNode.class);
        if (body == null || !"OK".equals(body.path("status").asText())) {
            throw new RestClientException("JSearch answered without status OK"); // no URL or key in the message
        }
        List<Job> jobs = parse(body);
        cache.values().removeIf(s -> s.loadedAt().plus(KEEP).isBefore(Instant.now())); // drop old results
        cache.put(key, new Saved(Instant.now(), jobs));
        return jobs;
    }

    // Package-private so the test can feed it made-up JSON without any request.
    List<Job> parse(JsonNode body) {
        List<Job> out = new ArrayList<>();
        for (JsonNode r : body.path("data").path("jobs")) {
            String id = text(r, "job_uid"); // job_id is ~400 characters, too long for the database column
            String title = text(r, "job_title");
            if (id == null || title == null) continue;
            Job j = new Job();
            j.setSource(name());
            j.setExternalId(id);
            j.setTitle(title);
            j.setCompany(text(r, "employer_name"));
            j.setLocation(text(r, "job_location")); // job_city is empty for some jobs
            j.setUrl(text(r, "job_apply_link"));
            j.setDescription(r.path("job_description").asText(""));
            j.setPartialDescription(false); // JSearch sends the whole description
            if (yearlyRupees(text(r, "job_salary_string"), text(r, "job_salary_period"))) {
                if (r.path("job_min_salary").isNumber()) j.setSalaryMin(r.get("job_min_salary").asLong());
                if (r.path("job_max_salary").isNumber()) j.setSalaryMax(r.get("job_max_salary").asLong());
            }
            j.setPostedAt(parse(text(r, "job_posted_at_datetime_utc")));
            out.add(j);
        }
        return out;
    }

    // There is no currency field, so only the salary text can tell us it is rupees per year.
    static boolean yearlyRupees(String salaryText, String period) {
        if (salaryText == null) return false;
        if (period != null && !period.equalsIgnoreCase("YEAR")) return false; // e.g. MONTH or HOUR
        String s = salaryText.toLowerCase(Locale.ROOT);
        return RUPEES.matcher(s).find() && YEARLY.matcher(s).find();
    }

    private static String text(JsonNode n, String field) {
        String s = n.path(field).asText("").trim();
        return s.isEmpty() || s.equals("null") ? null : s;
    }

    private static Instant parse(String s) {
        if (s == null) return null; // some jobs have no date
        try { return Instant.parse(s); } catch (DateTimeParseException e) { return null; }
    }
}
