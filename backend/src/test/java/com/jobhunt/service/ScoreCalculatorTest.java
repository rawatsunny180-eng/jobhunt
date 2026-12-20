package com.jobhunt.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jobhunt.model.LocationFit;
import org.junit.jupiter.api.Test;

class ScoreCalculatorTest {

    @Test
    void perfectFitScores100() {
        assertEquals(100, ScoreCalculator.score(5, 0, 0, 1, LocationFit.MATCH).total());
    }

    @Test
    void halfTheSkillsGivesHalfTheSkillPoints() {
        assertEquals(30, ScoreCalculator.score(3, 3, 0, 1, LocationFit.MATCH).skills());
    }

    @Test
    void experienceDropsAsTheJobAsksForMoreYears() {
        assertEquals(25, ScoreCalculator.score(1, 0, 1, 1, LocationFit.MATCH).experience());
        assertEquals(10, ScoreCalculator.score(1, 0, 2, 1, LocationFit.MATCH).experience());
        assertEquals(0, ScoreCalculator.score(1, 0, 5, 1, LocationFit.MATCH).experience());
        assertEquals(15, ScoreCalculator.score(1, 0, null, 1, LocationFit.MATCH).experience());
    }

    @Test
    void noSkillsListedDoesNotDivideByZero() {
        assertEquals(30, ScoreCalculator.score(0, 0, null, 1, LocationFit.DIFFERENT).skills());
    }
}
