
package com.krikbuzz.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class FactBook {

    public record Fact(String topic, String text) { }

    private FactBook() { }

    public static final String REFUSAL =
            "I can only answer from this match's records, and they do not cover that.";

    public static boolean isSpeculative(String question) {
        return has(question.toLowerCase(Locale.ROOT),
                "will|going to|gonna|predict|chances?|odds|should|weather|who.{0,20}\\bwin(s)?\\b");
    }

    public static List<Fact> pickByKeywords(String question, List<Fact> facts) {

        String q = question.toLowerCase(Locale.ROOT);
        List<String> topics = new ArrayList<>();

        boolean strikeRate = has(q, "strike.?rate|batting rate");
        boolean economy = has(q, "economy|economical|runs per over");
        boolean compare = has(q, "compare|comparison|versus|\\bvs\\b");

        if (has(q, "run rate|required|chase|target|need"))
            topics.add("rate");

        if (has(q, "bat|batter|batsman|top scor|highest scor|striker")
                || strikeRate || compare)
            topics.add("batter");

       if (has(q, "bowl|bowler") || economy || compare)
    topics.add("bowler");

        if (has(q, "partnership"))
            topics.add("partnership");

        if (has(q, "four|six|boundar") || compare)
            topics.add("boundary");

        if (has(q, "extra|wide|no.?ball|byes"))
            topics.add("extras");

        if (has(q, "last over|previous over|this over"))
            topics.add("over");

        if (topics.isEmpty() &&
                has(q, "score|wicket|result|won|how many runs|total"))
            topics.add("score");

        List<Fact> picked = facts.stream()
                .filter(f -> topics.contains(f.topic()))
                .toList();

        // Keep only strike-rate facts for strike-rate questions.
        if (strikeRate) {
            picked = picked.stream()
                    .filter(f -> f.text().toLowerCase(Locale.ROOT)
                            .contains("batting strike rate"))
                    .toList();
        }

        // Keep only economy facts for economy questions.
        if (economy) {
            picked = picked.stream()
                    .filter(f -> f.text().toLowerCase(Locale.ROOT)
                            .contains("bowling economy"))
                    .toList();
        }

        // For a named player, return only facts mentioning that player.
        // Do not restrict results for comparison questions.
       // For a named player, return only that player's fact.
// For general questions, return facts for all players.
if (!compare && (strikeRate || economy)) {

    for (Fact fact : picked) {
        String text = fact.text();

        Matcher matcher = Pattern.compile(
                "^(.+?) has a (?:batting strike rate|bowling economy)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);

        if (matcher.find()) {
            String playerName = matcher.group(1).trim();

            if (q.contains(playerName.toLowerCase(Locale.ROOT))) {
                return List.of(fact);
            }
        }
    }
}
        return picked;
    }

    public static List<Fact> pickByIds(String reply, List<Fact> facts) {

        if (reply == null || !reply.trim().matches("[0-9,\\s]+"))
            return List.of();

        List<Fact> picked = new ArrayList<>();
        Matcher m = Pattern.compile("\\d{1,4}").matcher(reply);

        while (m.find() && picked.size() < 5) {
            int id = Integer.parseInt(m.group());

            if (id >= 1 && id <= facts.size()
                    && !picked.contains(facts.get(id - 1))) {
                picked.add(facts.get(id - 1));
            }
        }

        return picked;
    }

    private static boolean has(String q, String regex) {
        return Pattern.compile("\\b(" + regex + ")")
                .matcher(q)
                .find();
    }
}
