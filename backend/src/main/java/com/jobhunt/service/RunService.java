package com.jobhunt.service;

import com.jobhunt.agent.GeminiClient;
import com.jobhunt.agent.JobAgent;
import com.jobhunt.dto.*;
import com.jobhunt.model.*;
import com.jobhunt.repo.*;
import java.util.Optional;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

// Starts searches and reports their progress.
@Service
public class RunService {

    private final SearchRunRepository runs;
    private final RunStepRepository steps;
    private final RunStore store;
    private final JobAgent agent;
    private final GeminiClient gemini;
    private final JobSearchService search;
    private final ThreadPoolTaskExecutor agentExecutor;

    public RunService(SearchRunRepository runs, RunStepRepository steps, RunStore store, JobAgent agent,
            GeminiClient gemini, JobSearchService search, ThreadPoolTaskExecutor agentExecutor) {
        this.runs = runs;
        this.steps = steps;
        this.store = store;
        this.agent = agent;
        this.gemini = gemini;
        this.search = search;
        this.agentExecutor = agentExecutor;
    }

    public StatusDto status() {
        return new StatusDto(gemini.ready(), gemini.model(), search.enabledSources());
    }

    // synchronized: two quick clicks can't start two searches.
    public synchronized RunDto start(Long userId, String auth, RunRequest req) {
        if (!gemini.ready()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add GEMINI_API_KEY to .env first.");
        if (search.enabledSources().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No job source is set up. Add your Adzuna keys to .env.");
        }
        if (runs.existsByUserIdAndStatus(userId, RunStatus.RUNNING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A search is already running.");
        }
        SearchRun r = new SearchRun();
        r.setUserId(userId);
        r.setRole(req.role().trim());
        r.setLocation(req.location().trim());
        r.setMaxYears(req.maxYears());
        SearchRun run = runs.save(r);
        try {
            agentExecutor.execute(() -> agent.run(run, auth)); // returns at once; the agent works in the background
        } catch (TaskRejectedException e) {
            store.fail(run.getId(), "Too many searches are waiting. Try again in a minute.");
        }
        return get(userId, run.getId());
    }

    public RunDto get(Long userId, Long id) {
        return runs.findByIdAndUserId(id, userId).map(this::toDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Search not found"));
    }

    public Optional<RunDto> latest(Long userId) {
        return runs.findFirstByUserIdOrderByIdDesc(userId).map(this::toDto);
    }

    private RunDto toDto(SearchRun r) {
        return RunDto.from(r, steps.findByRunIdOrderById(r.getId()));
    }
}
