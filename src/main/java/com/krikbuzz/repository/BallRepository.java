package com.krikbuzz.repository;

import com.krikbuzz.entity.Ball;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface BallRepository extends JpaRepository<Ball, Long> {
    List<Ball> findByMatchIdOrderBySeqAsc(String matchId);
    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, long seq);
    List<Ball> findByCommentaryIsNullOrderBySeqAsc();

    @Modifying
    @Query("update Ball b set b.commentary = :text, b.commentarySource = :source where b.id = :id")
    int saveCommentary(@Param("id") Long id, @Param("text") String text, @Param("source") String source);

    @Modifying
    @Query("delete from Ball b where b.matchId = :matchId")
    void deleteMatchBalls(@Param("matchId") String matchId);
}
