package com.krikbuzz.domain;

import java.util.List;

/** Player ids of one team: batting order and the bowlers in rotation order. */
public record Squad(List<Long> batters, List<Long> bowlers) {
}
