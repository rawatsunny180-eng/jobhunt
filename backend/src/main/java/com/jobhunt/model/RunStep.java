package com.jobhunt.model;

import jakarta.persistence.*;
import java.time.Instant;

// One line of the live progress list, e.g. "Searched 'java developer': 9 jobs".
@Entity
public class RunStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long runId;
    @Column(nullable = false, length = 500)
    private String message;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected RunStep() {} // JPA needs an empty constructor

    public RunStep(Long runId, String message) {
        this.runId = runId;
        this.message = message.length() > 500 ? message.substring(0, 500) : message;
    }

    public Long getId() { return id; }
    public Long getRunId() { return runId; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
