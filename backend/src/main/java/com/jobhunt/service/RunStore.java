package com.jobhunt.service;

import com.jobhunt.model.*;
import com.jobhunt.repo.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// All database writes made during a search. Each method is its own short transaction, so progress shows up at once.
@Service
public class RunStore {

    private final SearchRunRepository runs;
    private final RunStepRepository steps;
    private final JobMatchRepository matches;

    public RunStore(SearchRunRepository runs, RunStepRepository steps, JobMatchRepository matches) {
        this.runs = runs;
        this.steps = steps;
        this.matches = matches;
    }

    public void step(Long runId, String message) {
        steps.save(new RunStep(runId, message));
    }

    @Transactional
    public void finish(Long runId, String summary) {
        end(runId, RunStatus.DONE, summary, null);
    }

    @Transactional
    public void fail(Long runId, String error) {
        end(runId, RunStatus.FAILED, null, error);
    }

    private void end(Long runId, RunStatus status, String summary, String error) {
        SearchRun r = runs.findById(runId).orElseThrow();
        r.setStatus(status);
        r.setSummary(summary);
        r.setError(error);
        r.setFinishedAt(Instant.now());
    }

    public Set<Long> knownJobIds(Long userId) {
        return new HashSet<>(matches.findJobIds(userId));
    }

    @Transactional
    public void saveMatch(SearchRun run, Job job, ScoreCalculator.Score score, List<String> have, List<String> missing,
            Integer minYears, JobLevel level, String reason) {
        JobMatch m = matches.findByUserIdAndJobId(run.getUserId(), job.getId()).orElseGet(JobMatch::new);
        m.setUserId(run.getUserId());
        m.setJob(job);
        m.setRunId(run.getId());
        m.setScore(score.total());
        m.setSkillScore(score.skills());
        m.setExperienceScore(score.experience());
        m.setLocationScore(score.location());
        m.setMatchedSkills(have);
        m.setMissingSkills(missing);
        m.setMinYears(minYears);
        m.setLevel(level);
        m.setReason(reason);
        m.setUpdatedAt(Instant.now());
        matches.save(m);
    }

    // If the app was closed in the middle of a search, that search can't continue. Mark it, so a new one can start.
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void failInterruptedRuns() {
        runs.findByStatus(RunStatus.RUNNING).forEach(r -> end(r.getId(), RunStatus.FAILED, null,
                "The app was restarted during this search. Please start it again."));
    }
}
