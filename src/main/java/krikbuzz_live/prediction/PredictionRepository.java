package krikbuzz_live.prediction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PredictionRepository
        extends JpaRepository<Prediction, Long> {

    boolean existsByUserIdAndMatchIdAndInningsAndOverNumber(
            Long userId,
            String matchId,
            int innings,
            int overNumber
    );

    List<Prediction>
    findByMatchIdAndInningsAndOverNumberAndSettledFalse(
            String matchId,
            int innings,
            int overNumber
    );

    List<Prediction> findByMatchIdAndSettledTrue(
            String matchId
    );
}