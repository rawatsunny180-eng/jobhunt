package com.jobhunt.dto;

import java.util.List;

// What the agent knows about the user, collected from DevProfile.
// This is sent to Gemini, so it deliberately has no name, email, phone or photo.
public record CandidateProfile(String headline, String summary, String location, List<String> skills,
        List<String> education, List<String> experience, List<String> certifications, List<String> achievements,
        List<String> projects, List<String> codingStats) {

    // Enough to judge a job against? Skills, projects or experience must exist.
    public boolean isEmpty() {
        return skills.isEmpty() && projects.isEmpty() && experience.isEmpty();
    }
}
