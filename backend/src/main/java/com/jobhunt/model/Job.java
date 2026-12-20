package com.jobhunt.model;

import jakarta.persistence.*;
import java.time.Instant;

// One job posting from a job source. (source, externalId) is unique, so the same posting is stored once.
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"source", "external_id"}))
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String source; // "JSearch" or "Greenhouse"
    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(nullable = false, length = 500)
    private String title;
    private String company;
    @Column(length = 500)
    private String location;
    @Column(columnDefinition = "text")
    private String url;
    @Column(columnDefinition = "text")
    private String description;
    private boolean partialDescription; // true = the source sent only the first part of the description

    private Long salaryMin; // rupees per year; null = not stated
    private Long salaryMax;
    private boolean salaryEstimated; // true = the source's guess, not from the employer
    private Instant postedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isPartialDescription() { return partialDescription; }
    public void setPartialDescription(boolean partialDescription) { this.partialDescription = partialDescription; }
    public Long getSalaryMin() { return salaryMin; }
    public void setSalaryMin(Long salaryMin) { this.salaryMin = salaryMin; }
    public Long getSalaryMax() { return salaryMax; }
    public void setSalaryMax(Long salaryMax) { this.salaryMax = salaryMax; }
    public boolean isSalaryEstimated() { return salaryEstimated; }
    public void setSalaryEstimated(boolean salaryEstimated) { this.salaryEstimated = salaryEstimated; }
    public Instant getPostedAt() { return postedAt; }
    public void setPostedAt(Instant postedAt) { this.postedAt = postedAt; }
}
