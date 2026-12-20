package com.jobhunt.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobhunt.dto.CandidateProfile;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

// Talks to the DevProfile app's REST API. "auth" is the user's own "Bearer ..." header, passed on as it is,
// so DevProfile only ever returns that user's data.
@Service
public class DevProfileClient {

    private static final Logger log = LoggerFactory.getLogger(DevProfileClient.class);

    private final RestClient http;
    private final String baseUrl;

    public DevProfileClient(RestClient http, @Value("${app.devprofile-url}") String baseUrl) {
        this.http = http;
        this.baseUrl = baseUrl.replaceAll("/$", "");
    }

    // Google sign-in happens in DevProfile: it checks the Google token and returns {token, user}.
    public JsonNode signIn(String idToken) {
        return call(() -> http.post().uri(baseUrl + "/auth/google").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("idToken", idToken)).retrieve().body(JsonNode.class));
    }

    public JsonNode me(String auth) {
        return get("/me", auth);
    }

    // withStats = true also asks DevProfile for GitHub projects and LeetCode/Codeforces numbers (slower).
    public CandidateProfile candidate(String auth, boolean withStats) {
        JsonNode profile = get("/profile", auth);
        Map<String, List<String>> items = new HashMap<>();
        for (JsonNode i : get("/items", auth)) {
            items.computeIfAbsent(i.path("type").asText(), k -> new ArrayList<>()).add(describe(i));
        }
        List<String> projects = new ArrayList<>();
        List<String> stats = new ArrayList<>();
        if (withStats) addPlatformData(profile, projects, stats);
        return new CandidateProfile(text(profile, "headline"), text(profile, "summary"), text(profile, "location"),
                items.getOrDefault("SKILL", List.of()), items.getOrDefault("EDUCATION", List.of()),
                items.getOrDefault("EXPERIENCE", List.of()), items.getOrDefault("CERTIFICATION", List.of()),
                items.getOrDefault("ACHIEVEMENT", List.of()), projects, stats);
    }

    // POST /resume returns the stats. Sent WITHOUT the login token on purpose: with one,
    // DevProfile would save a new resume for the user on every job search.
    private void addPlatformData(JsonNode profile, List<String> projects, List<String> stats) {
        Map<String, String> names = new HashMap<>();
        for (String f : List.of("githubUsername", "leetcodeUsername", "codeforcesHandle")) {
            if (text(profile, f) != null) names.put(f, text(profile, f));
        }
        if (names.isEmpty()) return;
        try {
            JsonNode r = http.post().uri(baseUrl + "/resume").contentType(MediaType.APPLICATION_JSON)
                    .body(names).retrieve().body(JsonNode.class);
            if (r == null) return;
            for (JsonNode p : r.path("platforms")) {
                for (JsonNode pr : p.path("projects")) {
                    projects.add(join(": ", join(", ", text(pr, "name"), text(pr, "language")), text(pr, "description")));
                }
                JsonNode c = p.path("competitive");
                if (c.path("solvedCount").asInt() > 0) {
                    stats.add(p.path("platform").asText() + ": " + c.path("solvedCount").asInt() + " problems solved");
                }
            }
        } catch (RestClientException e) { // stats are a bonus; search without them
            log.warn("DevProfile stats unavailable: {}", e.getClass().getSimpleName());
        }
    }

    // {title: "B.Tech CSE", organization: "PPSU", grade: "8.0"} -> "B.Tech CSE, PPSU, 8.0"
    private static String describe(JsonNode i) {
        String head = join(", ", text(i, "title"), text(i, "organization"), text(i, "grade"));
        String start = text(i, "startDate");
        if ("EXPERIENCE".equals(i.path("type").asText()) && start != null) {
            head += " (" + start + " to " + Objects.requireNonNullElse(text(i, "endDate"), "present") + ")";
        }
        return join(": ", head, text(i, "description"));
    }

    private static String join(String sep, String... parts) {
        return String.join(sep, Arrays.stream(parts).filter(Objects::nonNull).toList());
    }

    private static String text(JsonNode n, String field) {
        String s = n.path(field).asText("").trim();
        return s.isEmpty() || s.equals("null") ? null : s;
    }

    private JsonNode get(String path, String auth) {
        return call(() -> http.get().uri(baseUrl + path).header("Authorization", auth).retrieve().body(JsonNode.class));
    }

    private JsonNode call(java.util.function.Supplier<JsonNode> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again.");
        } catch (ResourceAccessException e) { // no connection at all: DevProfile is down or timed out
            log.warn("DevProfile unreachable: {}", e.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Can't reach DevProfile. Start it first, then try again.");
        } catch (RestClientResponseException e) { // DevProfile answered, but with an error status (e.g. 500)
            log.warn("DevProfile returned error status {}", e.getStatusCode().value());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "DevProfile had a problem. Check its log.");
        } catch (RestClientException e) { // DevProfile answered, but the reply could not be read
            log.warn("DevProfile reply unreadable: {}", e.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "DevProfile had a problem. Check its log.");
        }
    }
}
