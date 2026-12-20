package com.jobhunt.dto;

import com.jobhunt.model.RunStatus;
import com.jobhunt.model.RunStep;
import com.jobhunt.model.SearchRun;
import java.time.Instant;
import java.util.List;

public record RunDto(Long id, RunStatus status, String role, String location, int maxYears, String summary,
        String error, Instant startedAt, Instant finishedAt, List<String> steps) {

    public static RunDto from(SearchRun r, List<RunStep> steps) {
        return new RunDto(r.getId(), r.getStatus(), r.getRole(), r.getLocation(), r.getMaxYears(), r.getSummary(),
                r.getError(), r.getStartedAt(), r.getFinishedAt(), steps.stream().map(RunStep::getMessage).toList());
    }
}
