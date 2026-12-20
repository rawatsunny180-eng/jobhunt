package com.jobhunt.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobhunt.dto.CandidateProfile;
import com.jobhunt.service.DevProfileClient;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

// Login and profile data. JobHunt has no user table: these calls are passed on to DevProfile.
@RestController
@RequestMapping("/api")
public class AccountController {

    public record GoogleLogin(@NotBlank String idToken) {}

    private final DevProfileClient devProfile;

    public AccountController(DevProfileClient devProfile) {
        this.devProfile = devProfile;
    }

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "ok"); }

    @PostMapping("/auth/google")
    public JsonNode google(@Valid @RequestBody GoogleLogin body) { return devProfile.signIn(body.idToken()); }

    @GetMapping("/me")
    public JsonNode me(@RequestHeader("Authorization") String auth) { return devProfile.me(auth); }

    @GetMapping("/candidate")
    public CandidateProfile candidate(@RequestHeader("Authorization") String auth) {
        return devProfile.candidate(auth, false);
    }
}
