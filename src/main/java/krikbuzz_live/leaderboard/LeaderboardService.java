package krikbuzz_live.leaderboard;

import krikbuzz_live.prediction.Prediction;
import krikbuzz_live.prediction.PredictionRepository;
import krikbuzz_live.auth.UserRepository;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class LeaderboardService {

    private final PredictionRepository predictionRepository;
    private final UserRepository userRepository;

    public LeaderboardService(
            PredictionRepository predictionRepository,
            UserRepository userRepository) {

        this.predictionRepository = predictionRepository;
        this.userRepository = userRepository;
    }

    public List<Map<String, Object>> getLeaderboard(
            String matchId) {

        Map<Long, Integer> scores = new HashMap<>();

        List<Prediction> predictions =
                predictionRepository
                        .findByMatchIdAndSettledTrue(matchId);

        for (Prediction prediction : predictions) {

            scores.merge(
                    prediction.getUserId(),
                    prediction.getPoints(),
                    Integer::sum
            );
        }

        List<Map<String, Object>> leaderboard =
                new ArrayList<>();

        scores.entrySet()
                .stream()
                .sorted(
                        Map.Entry.<Long, Integer>comparingByValue()
                                .reversed()
                                .thenComparing(Map.Entry.comparingByKey())
                )
                .forEach(entry -> {

                    String name = userRepository
                            .findById(entry.getKey())
                            .map(user -> user.getName())
                            .orElse("Unknown Fan");

                    Map<String, Object> row = new LinkedHashMap<>();

                    row.put("rank", leaderboard.size() + 1);
                    row.put("userId", entry.getKey());
                    row.put("name", name);
                    row.put("points", entry.getValue());

                    leaderboard.add(row);
                });

        return leaderboard;
    }
}