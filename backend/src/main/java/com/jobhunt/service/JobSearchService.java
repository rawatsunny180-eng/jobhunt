package com.jobhunt.service;

import com.jobhunt.model.Job;
import com.jobhunt.repo.JobRepository;
import com.jobhunt.source.JobSource;
import java.util.*;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

// Asks every enabled source, drops jobs that are clearly too senior, and saves the rest to the database.
@Service
public class JobSearchService {

    private static final Logger log = LoggerFactory.getLogger(JobSearchService.class);
    private static final Pattern SENIOR = Pattern.compile(
            "\\b(senior|sr|staff|lead|principal|manager|director|architect|head|vp)\\b", Pattern.CASE_INSENSITIVE);

    public record Result(List<Job> jobs, List<String> failedSources) {}

    private final List<JobSource> sources; // Spring gives us every class that implements JobSource
    private final JobRepository jobs;

    public JobSearchService(List<JobSource> sources, JobRepository jobs) {
        this.sources = sources;
        this.jobs = jobs;
    }

    public List<String> enabledSources() {
        return sources.stream().filter(JobSource::enabled).map(JobSource::name).toList();
    }

    public Result search(String query, String location, int maxYears) {
        List<Job> found = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (JobSource s : sources) {
            if (!s.enabled()) continue;
            try {
                for (Job j : s.search(query, location)) {
                    if (maxYears <= 2 && isSenior(j.getTitle())) continue;
                    found.add(save(j));
                }
            } catch (RestClientException e) { // one broken source must not stop the search
                log.warn("{} search failed: {}", s.name(), e.getClass().getSimpleName()); // no message: URLs hold API keys
                failed.add(s.name());
            }
        }
        return new Result(found, failed);
    }

    static boolean isSenior(String title) {
        return SENIOR.matcher(title).find();
    }

    // Already stored? Refresh it and keep its id. Otherwise insert it.
    // The fresh Job is copied, never changed, because GreenhouseSource keeps it in its cache.
    private Job save(Job fresh) {
        Job row = jobs.findBySourceAndExternalId(fresh.getSource(), fresh.getExternalId()).orElseGet(Job::new);
        row.setSource(fresh.getSource());
        row.setExternalId(fresh.getExternalId());
        row.setTitle(cut(fresh.getTitle(), 500));
        row.setCompany(cut(fresh.getCompany(), 255));
        row.setLocation(cut(fresh.getLocation(), 500));
        row.setUrl(fresh.getUrl());
        row.setDescription(fresh.getDescription());
        row.setPartialDescription(fresh.isPartialDescription());
        row.setSalaryMin(fresh.getSalaryMin());
        row.setSalaryMax(fresh.getSalaryMax());
        row.setSalaryEstimated(fresh.isSalaryEstimated());
        row.setPostedAt(fresh.getPostedAt());
        return jobs.save(row);
    }

    private static String cut(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
