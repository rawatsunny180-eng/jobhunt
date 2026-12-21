package com.jobhunt.service;

import com.jobhunt.model.JobLevel;
import com.jobhunt.model.LocationFit;

// The AI reads the job; this class does the maths. Same facts in, same score out, and every point can be explained.
//   Skills      60 points: share of the required skills you have
//   Experience  25 points: does the job ask for more years than you chose?
//   Location    15 points
public final class ScoreCalculator {

    public record Score(int skills, int experience, int location) {
        public int total() { return skills + experience + location; }
    }

    private ScoreCalculator() {}

    public static Score score(int matched, int missing, Integer minYears, JobLevel level, int maxYears, LocationFit fit) {
        int required = matched + missing;
        int skills = required == 0 ? 30 : Math.round(60f * matched / required); // no skills listed = half points

        // A real number of years always wins. Only when the posting gives none do we fall back to the level.
        int experience;
        if (minYears == null) experience = level == null ? 15 : switch (level) { // null level = not stated
            case FRESHER, JUNIOR -> 25; // counts as fitting
            case MID -> 10;             // like one year over
            case SENIOR -> 0;           // far over
        };
        else if (minYears <= maxYears) experience = 25;
        else if (minYears == maxYears + 1) experience = 10; // one year over: still worth trying
        else experience = 0;

        int location = switch (fit) {
            case MATCH, REMOTE -> 15;
            case UNKNOWN -> 7;
            case DIFFERENT -> 0;
        };
        return new Score(skills, experience, location);
    }
}
