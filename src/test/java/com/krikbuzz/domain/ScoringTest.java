package com.krikbuzz.domain;

import org.junit.jupiter.api.Test;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class ScoringTest {

    private InningsState innings() {
        return new InningsState(1, Squads.team(1), Squads.team(100), 20, null);
    }

    @Test
    void oddRunsChangeStrikeAndEvenRunsDoNot() {
        InningsState in = innings();
        in.apply(BallInput.runs(1));
        assertEquals(2, in.getStrikerId());
        in.apply(BallInput.runs(2));
        assertEquals(2, in.getStrikerId());
    }

    @Test
    void overEndsAfterSixLegalBallsAndStrikeSwaps() {
        InningsState in = innings();
        for (int i = 0; i < 6; i++) in.apply(BallInput.runs(0));
        assertEquals("1.0", in.overs());
        assertEquals(2, in.getStrikerId());
        assertEquals(107, in.currentBowlerId(), "next over uses the next bowler");
    }

    @Test
    void wideAddsARunButIsNotALegalBallOrABallFaced() {
        InningsState in = innings();
        in.apply(BallInput.extra(ExtraType.WIDE, 1));
        assertEquals(1, in.getRuns());
        assertEquals(0, in.getLegalBalls());
        assertEquals(0, in.getBatters().get(1L).getBalls());
        assertEquals(1, in.getBowlers().get(106L).getRuns());
    }

    @Test
    void wideWithOneRunRunChangesStrike() {
        InningsState in = innings();
        in.apply(BallInput.extra(ExtraType.WIDE, 2));
        assertEquals(2, in.getStrikerId());
    }

    @Test
    void noBallGivesBatRunsAndAFreeHit() {
        InningsState in = innings();
        in.apply(new BallInput(4, ExtraType.NO_BALL, 1, WicketType.NONE, false));
        assertEquals(5, in.getRuns());
        assertEquals(4, in.getBatters().get(1L).getRuns());
        assertTrue(in.isFreeHit());
        assertThrows(IllegalArgumentException.class, () -> in.apply(BallInput.out(WicketType.BOWLED)));
        in.apply(BallInput.runs(0));
        assertFalse(in.isFreeHit());
    }

    @Test
    void byesAreNotChargedToTheBowler() {
        InningsState in = innings();
        in.apply(BallInput.extra(ExtraType.LEG_BYE, 1));
        assertEquals(1, in.getRuns());
        assertEquals(0, in.getBowlers().get(106L).getRuns());
        assertEquals(1, in.getLegalBalls());
    }

    @Test
    void wicketBringsInTheNextBatterAndCreditsTheBowler() {
        InningsState in = innings();
        BallRecord r = in.apply(BallInput.out(WicketType.BOWLED));
        assertEquals(1L, r.dismissedId());
        assertEquals(3, in.getStrikerId());
        assertEquals(1, in.getBowlers().get(106L).getWickets());
    }

    @Test
    void runOutOfNonStrikerIsNotABowlerWicket() {
        InningsState in = innings();
        in.apply(new BallInput(1, ExtraType.NONE, 0, WicketType.RUN_OUT, true));
        assertEquals(1, in.getWickets());
        assertEquals(0, in.getBowlers().get(106L).getWickets());
        assertTrue(in.getBatters().get(2L).isOut());
    }

    @Test
    void tenWicketsEndTheInnings() {
        InningsState in = innings();
        for (int i = 0; i < 10; i++) in.apply(BallInput.out(WicketType.LBW));
        assertTrue(in.isComplete());
        assertThrows(IllegalStateException.class, () -> in.apply(BallInput.runs(1)));
    }

    @Test
    void runRateUsesLegalBalls() {
        InningsState in = innings();
        for (int i = 0; i < 3; i++) in.apply(BallInput.runs(2));
        assertEquals(12.0, in.runRate());
    }

    @Test
    void secondInningsStopsWhenTargetIsReached() {
        MatchState m = new MatchState(Squads.team(1), Squads.team(100), 1);
        for (int i = 0; i < 6; i++) m.apply(BallInput.runs(1));
        assertEquals(7, m.current().getTarget());
        m.apply(BallInput.runs(6));
        m.apply(BallInput.runs(1));
        assertTrue(m.isComplete());
        assertEquals(0, m.openPredictionOver());
    }

    @Test
    void predictionOverMovesOnOnceTheOverStarts() {
        MatchState m = new MatchState(Squads.team(1), Squads.team(100), 20);
        assertEquals(1, m.openPredictionOver());
        m.apply(BallInput.extra(ExtraType.WIDE, 1));
        assertEquals(2, m.openPredictionOver(), "a wide also locks the over");
    }

    @Test
    void simulatorProducesOnlyValidDeliveriesForManyFullMatches() {
        for (int seed = 0; seed < 300; seed++) {
            MatchState m = new MatchState(Squads.team(1), Squads.team(100), 20);
            DeliveryGenerator gen = new DeliveryGenerator(new Random(seed));
            int balls = 0;
            while (!m.isComplete()) {
                m.apply(gen.next(m.current().isFreeHit()));
                assertTrue(++balls < 600);
            }
            for (InningsState in : m.allInnings()) {
                int batRuns = in.getBatters().values().stream().mapToInt(BatterStats::getRuns).sum();
                assertEquals(in.getRuns(), batRuns + in.getExtras());
                assertTrue(in.getLegalBalls() <= 120 && in.getWickets() <= 10);
                in.getBowlers().values().forEach(b -> assertTrue(b.getLegalBalls() <= 24));
            }
        }
    }

    @Test
    void picksStayOpenUntilTheOverStarts() {
        MatchState m = new MatchState(Squads.team(1), Squads.team(100), 20);
        assertTrue(m.acceptsPrediction(1, 1));
        assertTrue(m.acceptsPrediction(1, 3));
        assertTrue(m.acceptsPrediction(2, 1));
        assertFalse(m.acceptsPrediction(1, 21));
        assertFalse(m.acceptsPrediction(3, 1));
        m.apply(BallInput.runs(1));
        assertFalse(m.acceptsPrediction(1, 1));
        assertTrue(m.acceptsPrediction(1, 2));
    }
}
