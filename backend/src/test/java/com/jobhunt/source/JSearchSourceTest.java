package com.jobhunt.source;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.jobhunt.model.Job;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

// Made-up data in the real search-v2 format. MockRestServiceServer answers instead of JSearch, so no real request is sent.
class JSearchSourceTest {

    private static final String BODY = """
            {"status": "OK", "request_id": "test",
             "parameters": {"query": "java developer in Bengaluru", "country": "in"},
             "data": {"cursor": "abc", "jobs": [
               {"job_id": "a-very-long-id", "job_uid": "uid-1", "job_title": "Java Developer", "employer_name": "Acme",
                "job_city": "Bengaluru", "job_location": "Bengaluru, Karnataka",
                "job_apply_link": "https://in.linkedin.com/jobs/view/1", "job_description": "Java, Spring Boot, SQL.",
                "job_posted_at_datetime_utc": "2026-12-15T00:00:00.000Z",
                "job_salary_string": "\u20B96,00,000 - \u20B99,00,000 a year",
                "job_min_salary": 600000, "job_max_salary": 900000, "job_salary_period": "YEAR"},
               {"job_uid": "uid-2", "job_title": "Backend Engineer", "employer_name": "Beta",
                "job_city": null, "job_location": "India",
                "job_apply_link": "https://www.shine.com/jobs/2", "job_description": "Go and Java.",
                "job_posted_at_datetime_utc": null,
                "job_salary_string": null, "job_min_salary": 50000, "job_max_salary": 70000, "job_salary_period": "MONTH"}
             ]}}
            """;

    private static final String URL = "https://api.openwebninja.com/jsearch/search-v2?query=java%20developer%20in%20Bengaluru&country=in";

    @Test
    void readsJobsAndAsksOnlyOnceAnHour() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(ExpectedCount.once(), requestTo(URL))
                .andExpect(header("x-api-key", "test-key"))
                .andRespond(withSuccess(BODY, MediaType.APPLICATION_JSON));
        JSearchSource source = new JSearchSource(builder.build(), "https://api.openwebninja.com/jsearch", "test-key", "in");

        List<Job> jobs = source.search("java developer", "Bengaluru");
        assertEquals(jobs, source.search("Java developer", "Bengaluru")); // second search comes from the cache
        server.verify(); // fails if more than one request was sent

        assertEquals(2, jobs.size());
        Job first = jobs.get(0);
        assertEquals("JSearch", first.getSource());
        assertEquals("uid-1", first.getExternalId());
        assertEquals("Acme", first.getCompany());
        assertEquals("Bengaluru, Karnataka", first.getLocation());
        assertEquals("https://in.linkedin.com/jobs/view/1", first.getUrl());
        assertFalse(first.isPartialDescription());
        assertEquals(600000L, first.getSalaryMin());
        assertEquals(900000L, first.getSalaryMax());
        assertEquals(Instant.parse("2026-12-15T00:00:00Z"), first.getPostedAt());

        Job second = jobs.get(1);
        assertEquals("India", second.getLocation()); // job_location even when job_city is empty
        assertNull(second.getPostedAt());            // missing date is fine
        assertNull(second.getSalaryMin());           // monthly, no rupee text: not trusted
    }

    @Test
    void salaryOnlyWhenTextShowsYearlyRupees() {
        assertTrue(JSearchSource.yearlyRupees("\u20B96L - \u20B99L a year", "YEAR"));
        assertTrue(JSearchSource.yearlyRupees("INR 600000 per annum", null));
        assertFalse(JSearchSource.yearlyRupees("$90K - $120K a year", "YEAR"));   // dollars
        assertFalse(JSearchSource.yearlyRupees("\u20B950,000 a month", "MONTH"));  // monthly
        assertFalse(JSearchSource.yearlyRupees("\u20B96,00,000", null));           // no period
        assertFalse(JSearchSource.yearlyRupees(null, "YEAR"));
    }
}
