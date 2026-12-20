package com.jobhunt.model;

import jakarta.persistence.*;
import java.time.Instant;

// One press of "Find jobs". The browser keeps asking for this row (and its steps) to show live progress.
@Entity
public class SearchRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long userId; // the DevProfile user id
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RunStatus status = RunStatus.RUNNING;

    private String role;
    private String location;
    private int maxYears; // most years of experience a job may ask for

    @Column(columnDefinition = "text")
    private String summary; // the agent's closing note
    @Column(columnDefinition = "text")
    private String error;
    @Column(nullable = false)
    private Instant startedAt = Instant.now();
    private Instant finishedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public RunStatus getStatus() { return status; }
    public void setStatus(RunStatus status) { this.status = status; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public int getMaxYears() { return maxYears; }
    public void setMaxYears(int maxYears) { this.maxYears = maxYears; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
}
