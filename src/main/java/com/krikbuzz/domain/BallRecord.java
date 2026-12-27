package com.krikbuzz.domain;

/** A delivery after the rules were applied: where it happened and who was involved. */
public record BallRecord(BallInput input, int innings, int overNumber, int ballInOver,
                         long strikerId, long nonStrikerId, long bowlerId, Long dismissedId, boolean freeHit) {
}
