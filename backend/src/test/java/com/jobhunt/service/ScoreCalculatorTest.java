package com.jobhunt.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jobhunt.model.JobLevel;
import com.jobhunt.model.LocationFit;
import org.junit.jupiter.api.Test;

class ScoreCalculatorTest {

    @Test
    void perfectFitScores100() {
        assertEquals(100, ScoreCalculator.score(5, 0, 0, null, 1, LocationFit.MATCH).total());
    }

    @Test
    void halfTheSkillsGivesHalfTheSkillPoints() {
        assertEquals(30, ScoreCalculator.score(3, 3, 0, null, 1, LocationFit.MATCH).skills());
    }

    @Test
    void experienceDropsAsTheJobAsksForMoreYears() {
        assertEquals(25, ScoreCalculator.score(1, 0, 1, null, 1, LocationFit.MATCH).experience());
        assertEquals(10, ScoreCalculator.score(1, 0, 2, null, 1, LocationFit.MATCH).experience());
        assertEquals(0, ScoreCalculator.score(1, 0, 5, null, 1, LocationFit.MATCH).experience());
        assertEquals(15, ScoreCalculator.score(1, 0, null, null, 1, LocationFit.MATCH).experience());
    }

    @Test
    void withNoYearsTheLevelDecides() {
        assertEquals(25, ScoreCalculator.score(1, 0, null, JobLevel.FRESHER, 1, LocationFit.MATCH).experience());
        assertEquals(25, ScoreCalculator.score(1, 0, null, JobLevel.JUNIOR, 1, LocationFit.MATCH).experience());
        assertEquals(10, ScoreCalculator.score(1, 0, null, JobLevel.MID, 1, LocationFit.MATCH).experience());
        assertEquals(0, ScoreCalculator.score(1, 0, null, JobLevel.SENIOR, 1, LocationFit.MATCH).experience());
    }

    @Test
    void realYearsBeatTheLevel() {
        // The posting says 1 year, so the SENIOR guess is ignored.
        assertEquals(25, ScoreCalculator.score(1, 0, 1, JobLevel.SENIOR, 1, LocationFit.MATCH).experience());
    }

    @Test
    void noSkillsListedDoesNotDivideByZero() {
        assertEquals(30, ScoreCalculator.score(0, 0, null, null, 1, LocationFit.DIFFERENT).skills());
    }
}
