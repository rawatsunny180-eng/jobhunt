package com.jobhunt.web;

import com.jobhunt.dto.*;
import com.jobhunt.model.JobMatch;
import com.jobhunt.repo.JobMatchRepository;
import com.jobhunt.service.RunService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class JobController {

    private final RunService runs;
    private final JobMatchRepository matches;

    public JobController(RunService runs, JobMatchRepository matches) {
        this.runs = runs;
        this.matches = matches;
    }

    @GetMapping("/status")
    public StatusDto status() { return runs.status(); }

    @PostMapping("/runs")
    @ResponseStatus(HttpStatus.ACCEPTED) // 202: accepted, still working on it
    public RunDto start(@AuthenticationPrincipal Long userId, @RequestHeader("Authorization") String auth,
            @Valid @RequestBody RunRequest body) {
        return runs.start(userId, auth, body);
    }

    @GetMapping("/runs/{id}")
    public RunDto run(@AuthenticationPrincipal Long userId, @PathVariable Long id) { return runs.get(userId, id); }

    @GetMapping("/runs/latest")
    public ResponseEntity<RunDto> latest(@AuthenticationPrincipal Long userId) {
        return runs.latest(userId).map(ResponseEntity::ok).orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/matches")
    public List<MatchDto> matches(@AuthenticationPrincipal Long userId) {
        return matches.findVisible(userId).stream().map(MatchDto::from).toList();
    }

    // Hides the job but keeps the row, so later searches don't bring it back.
    @DeleteMapping("/matches/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void hide(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        JobMatch m = matches.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));
        m.setHidden(true);
        matches.save(m);
    }
}
