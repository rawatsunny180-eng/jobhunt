package com.jobhunt.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobhunt.model.Job;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

// Adzuna: a job search engine with an official API. Needs a free app id and key.
@Component
public class AdzunaSource implements JobSource {

    private final RestClient http;
    private final String baseUrl, appId, appKey, country;

    public AdzunaSource(RestClient http, @Value("${app.adzuna.base-url}") String baseUrl,
            @Value("${app.adzuna.app-id}") String appId, @Value("${app.adzuna.app-key}") String appKey,
            @Value("${app.adzuna.country}") String country) {
        this.http = http;
        this.baseUrl = baseUrl;
        this.appId = appId;
        this.appKey = appKey;
        this.country = country;
    }

    @Override public String name() { return "Adzuna"; }
    @Override public boolean enabled() { return !appId.isBlank() && !appKey.isBlank(); }

    @Override
    public List<Job> search(String query, String location) {
        // Try each name of the city until one gives results.
        for (String city : Locations.names(location)) {
            List<Job> jobs = fetch(query, city);
            if (!jobs.isEmpty()) return jobs;
        }
        return List.of();
    }

    private List<Job> fetch(String query, String city) {
        JsonNode body = http.get()
                .uri(baseUrl + "/jobs/{c}/search/1?app_id={id}&app_key={key}&results_per_page=20&max_days_old=45&what={q}&where={w}",
                        country, appId, appKey, query, city)
                .retrieve().body(JsonNode.class);
        List<Job> out = new ArrayList<>();
        if (body == null) return out;
        for (JsonNode r : body.path("results")) {
            Job j = new Job();
            j.setSource(name());
            j.setExternalId(r.path("id").asText());
            j.setTitle(HtmlText.clean(r.path("title").asText()));
            j.setCompany(r.path("company").path("display_name").asText(null));
            j.setLocation(r.path("location").path("display_name").asText(null));
            j.setUrl(r.path("redirect_url").asText(null));
            j.setDescription(HtmlText.clean(r.path("description").asText()));
            j.setPartialDescription(true);
            if (r.hasNonNull("salary_min")) j.setSalaryMin(r.get("salary_min").asLong());
            if (r.hasNonNull("salary_max")) j.setSalaryMax(r.get("salary_max").asLong());
            j.setSalaryEstimated("1".equals(r.path("salary_is_predicted").asText()));
            j.setPostedAt(parse(r.path("created").asText()));
            out.add(j);
        }
        return out;
    }

    private static Instant parse(String s) {
        try { return Instant.parse(s); } catch (DateTimeParseException e) { return null; }
    }
}
