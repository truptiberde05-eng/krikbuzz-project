package com.krikbuzz.repository;

import com.krikbuzz.entity.Prediction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    boolean existsByUserIdAndMatchIdAndRoundSeqAndInningsAndOverNo(Long userId, String matchId, long roundSeq,
                                                           int innings, int overNo);
    List<Prediction> findByMatchIdAndInningsAndSettledFalse(String matchId, int innings);
    List<Prediction> findTop50ByUserIdOrderByIdDesc(Long userId);

    /** Each row: userId, username, total points, predictions made, correct buckets, scored picks. */
    @Query("""
            select p.userId, u.username, sum(p.points), count(p),
                   sum(case when p.points >= 10 then 1 else 0 end),
                   sum(case when p.actualRuns is not null then 1 else 0 end)
            from Prediction p, User u
            where u.id = p.userId and p.matchId = :matchId
            group by p.userId, u.username
            order by sum(p.points) desc, u.username asc
            """)
    List<Object[]> leaderboard(@Param("matchId") String matchId);

    @Modifying
    @Query("delete from Prediction p where p.matchId = :matchId")
    void deleteMatchPredictions(@Param("matchId") String matchId);
}
