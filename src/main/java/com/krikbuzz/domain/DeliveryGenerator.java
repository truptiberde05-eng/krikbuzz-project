package com.krikbuzz.domain;

import java.util.Random;

/** Produces realistic random deliveries for the demo simulator. */
public class DeliveryGenerator {
    private final Random random;

    public DeliveryGenerator(Random random) { this.random = random; }

    public BallInput next(boolean freeHit) {
        int r = random.nextInt(100);
        if (r < 30) return BallInput.runs(0);
        if (r < 60) return BallInput.runs(1);
        if (r < 69) return BallInput.runs(2);
        if (r < 70) return BallInput.runs(3);
        if (r < 81) return BallInput.runs(4);
        if (r < 86) return BallInput.runs(6);
        if (r < 89) return BallInput.extra(ExtraType.WIDE, 1);
        if (r < 90) return BallInput.extra(ExtraType.NO_BALL, 1);
        if (r < 92) return BallInput.extra(ExtraType.LEG_BYE, 1);
        if (r < 93) return BallInput.extra(ExtraType.BYE, 1);
        if (freeHit) return BallInput.runs(1);
        WicketType[] types = {WicketType.CAUGHT, WicketType.CAUGHT, WicketType.CAUGHT, WicketType.BOWLED,
                WicketType.BOWLED, WicketType.LBW, WicketType.RUN_OUT, WicketType.STUMPED};
        return BallInput.out(types[random.nextInt(types.length)]);
    }
}
