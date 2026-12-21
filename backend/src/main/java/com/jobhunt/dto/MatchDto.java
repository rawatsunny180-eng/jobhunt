package com.jobhunt.dto;

import com.jobhunt.model.Job;
import com.jobhunt.model.JobLevel;
import com.jobhunt.model.JobMatch;
import java.time.Instant;
import java.util.List;

public record MatchDto(Long id, Long runId, int score, int skillScore, int experienceScore, int locationScore,
        List<String> matchedSkills, List<String> missingSkills, Integer minYears, JobLevel level, String reason,
        String title, String company, String location, String url, String source, boolean partialDescription,
        Long salaryMin, Long salaryMax, boolean salaryEstimated, Instant postedAt) {

    public static MatchDto from(JobMatch m) {
        Job j = m.getJob();
        return new MatchDto(m.getId(), m.getRunId(), m.getScore(), m.getSkillScore(), m.getExperienceScore(),
                m.getLocationScore(), m.getMatchedSkills(), m.getMissingSkills(), m.getMinYears(), m.getLevel(), m.getReason(),
                j.getTitle(), j.getCompany(), j.getLocation(), j.getUrl(), j.getSource(), j.isPartialDescription(),
                j.getSalaryMin(), j.getSalaryMax(), j.isSalaryEstimated(), j.getPostedAt());
    }
}
