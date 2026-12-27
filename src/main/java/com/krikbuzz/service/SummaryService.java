package com.krikbuzz.service;

import com.krikbuzz.ai.LlmClient;
import com.krikbuzz.domain.FactBook;
import com.krikbuzz.domain.Highlights;
import com.krikbuzz.domain.InningsState;
import com.krikbuzz.dto.Views.SummaryView;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Writes exactly three factual highlights when an innings finishes, off the scoring thread. */
@Service
public class SummaryService {
    private static final Logger log = LoggerFactory.getLogger(SummaryService.class);
    private static final String INSTRUCTION = """
            You are given numbered facts about a finished cricket innings. Choose the three most newsworthy.
            Reply with only their three numbers separated by commas.""";

    private final LlmClient llm;
    private final JdbcTemplate db;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    public SummaryService(LlmClient llm, JdbcTemplate db) {
        this.llm = llm;
        this.db = db;
    }

    /** {@code innings} must be complete, so it can no longer change. */
    public void submit(String matchId, long roundSeq, InningsState innings, String team, Map<Long, String> names) {
        worker.execute(() -> {
            try {
                write(matchId, roundSeq, innings, team, names);
            } catch (RuntimeException e) {
                log.warn("Innings summary failed for {}", matchId, e);
            }
        });
    }

    private void write(String matchId, long roundSeq, InningsState innings, String team, Map<Long, String> names) {
        List<FactBook.Fact> facts = Highlights.candidates(innings, team, names).stream()
                .map(text -> new FactBook.Fact("highlight", text)).toList();
        StringBuilder input = new StringBuilder();
        for (int i = 0; i < facts.size(); i++) input.append(i + 1).append(". ").append(facts.get(i).text()).append('\n');
        // The AI only chooses; the words shown are always the verified sentences.
        List<FactBook.Fact> picked = llm.generate(INSTRUCTION, input.toString(), false)
                .map(reply -> FactBook.pickByIds(reply, facts)).orElse(List.of());
        String source = picked.size() == 3 ? "GROQ" : "DATABASE";
        if (picked.size() != 3) picked = new ArrayList<>(facts.subList(0, 3));
        db.update("""
                insert into innings_summaries
                (match_id, round_seq, innings, batting_team, highlight_1, highlight_2, highlight_3, source)
                values (?, ?, ?, ?, ?, ?, ?, ?)""",
                matchId, roundSeq, innings.getNumber(), team,
                picked.get(0).text(), picked.get(1).text(), picked.get(2).text(), source);
    }

    /** The latest four finished innings, newest first. */
    public List<SummaryView> latest(String matchId) {
        return db.query("""
                select innings, batting_team, highlight_1, highlight_2, highlight_3, source
                from innings_summaries where match_id = ? order by round_seq desc, innings desc limit 4""",
                (rs, n) -> new SummaryView(rs.getInt(1), rs.getString(2),
                        List.of(rs.getString(3), rs.getString(4), rs.getString(5)), rs.getString(6)),
                matchId);
    }

    public void clear(String matchId) { db.update("delete from innings_summaries where match_id = ?", matchId); }

    @PreDestroy
    void stop() { worker.shutdownNow(); }
}
