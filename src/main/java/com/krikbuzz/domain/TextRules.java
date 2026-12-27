package com.krikbuzz.domain;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Deterministic text rules used with or without Groq. */
public final class TextRules {
    private TextRules() { }

    private static final Pattern BLOCKED = Pattern.compile(
            "\\b(idiot|stupid|moron|loser|bastard|bitch|asshole|fuck\\w*|shit\\w*|kill yourself|kys)\\b");
    private static final Pattern LINK = Pattern.compile("(https?://|www\\.)\\S+", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBERS = Pattern.compile(
            "\\d|\\b(one|two|three|five|seven|eight|nine|ten|eleven|twelve|twenty|thirty|forty|fifty|hundred)\\b");

    /** Returns why a chat message is rejected, or null when it is acceptable. */
    public static String rejectionReason(String message) {
        String text = message.toLowerCase(Locale.ROOT);
        if (BLOCKED.matcher(text).find()) return "Abusive language is not allowed";
        if (LINK.matcher(text).find()) return "Links are not allowed";
        if (text.matches("(?s).*(.)\\1{14,}.*")) return "Spam is not allowed";
        return null;
    }

    /**
     * AI text may add colour but never statistics. Rejects numbers, and words that claim an event
     * (four, six, wicket) which did not happen on this ball.
     */
    public static boolean isSafeColour(String ai, BallInput ball) {
        if (ai == null || ai.isBlank() || ai.length() > 220) return false;
        String text = ai.toLowerCase(Locale.ROOT);
        if (NUMBERS.matcher(text).find()) return false;
        if (ball.runsBat() != 4 && text.matches("(?s).*\\b(four|boundary)\\b.*")) return false;
        if (ball.runsBat() != 6 && text.matches("(?s).*\\b(six|sixer|maximum)\\b.*")) return false;
        return ball.wicket() != WicketType.NONE
                || !text.matches("(?s).*\\b(wicket|out|bowled|caught|dismissed|departs)\\b.*");
    }

    /** The factual part of commentary, built only from stored data. */
    public static String describe(String bowler, String batter, BallInput b) {
        String what;
        if (b.wicket() != WicketType.NONE) {
            what = "OUT! " + b.wicket().name().replace('_', ' ').toLowerCase(Locale.ROOT)
                    + (b.totalRuns() > 0 ? ", " + plural(b.totalRuns()) : "");
        } else {
            what = switch (b.extra()) {
                case WIDE -> "wide, " + plural(b.extraRuns());
                case NO_BALL -> "no ball, " + plural(b.totalRuns());
                case BYE -> "byes, " + plural(b.extraRuns());
                case LEG_BYE -> "leg byes, " + plural(b.extraRuns());
                case NONE -> switch (b.runsBat()) {
                    case 0 -> "no run";
                    case 4 -> "FOUR";
                    case 6 -> "SIX";
                    default -> plural(b.runsBat());
                };
            };
        }
        return bowler + " to " + batter + ", " + what + ".";
    }

    /** A canned colour line, chosen by sequence number so the same ball always reads the same. */
    public static String fallbackColour(long seq, BallInput b) {
        List<String> lines;
        if (b.wicket() != WicketType.NONE) lines = List.of("A huge moment in the contest.", "The fielding side is ecstatic.");
        else if (b.runsBat() == 6) lines = List.of("That has sailed into the stands!", "Clean, powerful striking.");
        else if (b.runsBat() == 4) lines = List.of("Raced away to the rope.", "Beautifully timed.");
        else if (!b.isLegal()) lines = List.of("The bowler has to deliver that again.", "Loose from the bowler.");
        else if (b.totalRuns() == 0) lines = List.of("Tight bowling.", "Pressure building.");
        else lines = List.of("Good running between the wickets.", "Keeping the scoreboard moving.");
        return lines.get((int) Math.floorMod(seq, (long) lines.size()));
    }

    private static String plural(int runs) { return runs + (runs == 1 ? " run" : " runs"); }
}
