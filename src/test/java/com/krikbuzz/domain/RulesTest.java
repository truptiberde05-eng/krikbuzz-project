package com.krikbuzz.domain;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class RulesTest {

    @Test
    void predictionPoints() {
        assertEquals(10, PredictionScorer.score("0-5", 5));
        assertEquals(10, PredictionScorer.score("6-10", 6));
        assertEquals(10, PredictionScorer.score("11+", 24));
        assertEquals(3, PredictionScorer.score("0-5", 6));
        assertEquals(3, PredictionScorer.score("11+", 10));
        assertEquals(0, PredictionScorer.score("0-5", 11));
        assertEquals(0, PredictionScorer.score("11+", 0));
    }

    @Test
    void speculativeQuestionsAreRecognised() {
        assertTrue(FactBook.isSpeculative("Who will win?"));
        assertTrue(FactBook.isSpeculative("Who wins this?"));
        assertFalse(FactBook.isSpeculative("Who is the top scorer?"));
        assertFalse(FactBook.isSpeculative("How many wickets have fallen?"));
    }

    @Test
    void highlightsComeFromScoredDeliveries() {
        InningsState in = new InningsState(1, Squads.team(1), Squads.team(100), 20, null);
        for (int i = 0; i < 6; i++) in.apply(BallInput.runs(2));
        Map<Long, String> names = new HashMap<>();
        for (long id = 1; id < 200; id++) names.put(id, "P" + id);
        List<String> out = Highlights.candidates(in, "Kings", names);
        assertTrue(out.size() >= 3);
        assertEquals("P1 top-scored for Kings with 12 from 6 balls.", out.get(0));
        assertEquals("The best partnership was 12 between P1 and P2.", out.get(1));
    }

    @Test
    void sixthMessageInTenSecondsIsRefused() {
        AtomicLong now = new AtomicLong();
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(5, 10_000, now::get);
        for (int i = 0; i < 5; i++) assertTrue(limiter.tryAcquire("u1"));
        assertFalse(limiter.tryAcquire("u1"));
        assertTrue(limiter.tryAcquire("u2"), "limit is per user");
        now.set(10_000);
        assertTrue(limiter.tryAcquire("u1"));
    }

    @Test
    void moderationRejectsAbuseAndLinks() {
        assertNotNull(TextRules.rejectionReason("you IDIOT"));
        assertNotNull(TextRules.rejectionReason("see www.spam.test"));
        assertNull(TextRules.rejectionReason("What a shot by the captain!"));
    }

    @Test
    void aiColourCannotInventStatisticsOrEvents() {
        BallInput single = BallInput.runs(1);
        assertTrue(TextRules.isSafeColour("Smart cricket from the pair.", single));
        assertFalse(TextRules.isSafeColour("He moves to 50.", single));
        assertFalse(TextRules.isSafeColour("A glorious six!", single));
        assertFalse(TextRules.isSafeColour("He is out!", single));
    }

    @Test
    void factsArePickedByKeywordOrAiIds() {
        List<FactBook.Fact> facts = List.of(new FactBook.Fact("score", "S"), new FactBook.Fact("batter", "B"),
                new FactBook.Fact("bowler", "W"));
        assertEquals("B", FactBook.pickByKeywords("Who is the top scorer?", facts).get(0).text());
        assertEquals("W", FactBook.pickByKeywords("best bowler?", facts).get(0).text());
        assertTrue(FactBook.pickByKeywords("hello", facts).isEmpty());
        assertEquals(2, FactBook.pickByIds("2, 3, 99", facts).size());
        assertTrue(FactBook.pickByIds("Kohli has 80 runs", facts).isEmpty());
    }
}
