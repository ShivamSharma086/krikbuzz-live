package krikbuzz_live.ball;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BallRepository
        extends JpaRepository<Ball, Long> {

    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
            String matchId, long seq);

    Optional<Ball> findFirstByMatchIdOrderBySeqDesc(
            String matchId);

    List<Ball> findByMatchIdAndInningsAndOverNumber(
            String matchId, int innings, int overNumber);
}