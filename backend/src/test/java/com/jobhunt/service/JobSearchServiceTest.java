package com.jobhunt.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.jobhunt.model.Job;
import com.jobhunt.repo.JobRepository;
import com.jobhunt.source.JobSource;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

class JobSearchServiceTest {

    private final JobRepository repo = mock(JobRepository.class);

    @Test
    void dropsSeniorTitlesAndSurvivesABrokenSource() {
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        JobSource good = source("Good");
        when(good.search(any(), any())).thenReturn(List.of(job("1", "Software Engineer"), job("2", "Senior Software Engineer")));
        JobSource broken = source("Broken");
        when(broken.search(any(), any())).thenThrow(new RestClientException("down"));

        var result = new JobSearchService(List.of(broken, good), repo).search("software", "Pune", 1);

        assertEquals(List.of("Software Engineer"), result.jobs().stream().map(Job::getTitle).toList());
        assertEquals(List.of("Broken"), result.failedSources());
    }

    @Test
    void seniorCheckLooksAtWholeWords() {
        assertTrue(JobSearchService.isSenior("Sr. Java Developer"));
        assertFalse(JobSearchService.isSenior("Associate Engineer, Leadership Tools"));
    }

    private static JobSource source(String name) {
        JobSource s = mock(JobSource.class);
        when(s.name()).thenReturn(name);
        when(s.enabled()).thenReturn(true);
        return s;
    }

    private static Job job(String id, String title) {
        Job j = new Job();
        j.setSource("Good");
        j.setExternalId(id);
        j.setTitle(title);
        return j;
    }
}
