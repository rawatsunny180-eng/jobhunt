package com.jobhunt.web;

import com.jobhunt.service.JobSearchService;
import org.springframework.web.bind.annotation.*;

// TEMPORARY (step 5): runs the job sources without Gemini, to check their data. Removed in step 6.
// Signed-in only, like every /api path except /api/health and /api/auth.
@RestController
@RequestMapping("/api/dev")
public class DevSearchController {

    private final JobSearchService search;

    public DevSearchController(JobSearchService search) {
        this.search = search;
    }

    // Example: GET /api/dev/search?q=java developer&city=Bengaluru&years=1
    @GetMapping("/search")
    public JobSearchService.Result search(@RequestParam String q, @RequestParam String city,
            @RequestParam(defaultValue = "1") int years) {
        return search.search(q, city, years);
    }
}
