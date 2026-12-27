package com.krikbuzz.domain;

import java.util.List;
import java.util.stream.LongStream;

final class Squads {
    static Squad team(long base) {
        return new Squad(LongStream.range(base, base + 11).boxed().toList(),
                LongStream.range(base + 6, base + 11).boxed().toList());
    }
    static List<Long> ids(long from, long to) { return LongStream.range(from, to).boxed().toList(); }
}
