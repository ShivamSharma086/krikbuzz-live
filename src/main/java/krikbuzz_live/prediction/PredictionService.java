package krikbuzz_live.prediction;

import krikbuzz_live.auth.User;
import krikbuzz_live.auth.UserRepository;
import krikbuzz_live.match.Match;
import krikbuzz_live.match.MatchRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PredictionService {

    private final PredictionRepository repository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;

    public PredictionService(
            PredictionRepository repository,
            MatchRepository matchRepository,
            UserRepository userRepository) {

        this.repository = repository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Prediction submitPrediction(
            String matchId,
            String email,
            PredictionRequest request) {

        Match match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        int currentOver = match.getLegalBalls() / 6;

        int nextOver = currentOver;

        if (match.getLegalBalls() % 6 != 0) {
            nextOver++;
        }

        if (!"LIVE".equalsIgnoreCase(match.getStatus())
                || request.innings() != match.getCurrentInnings()
                || request.over() != nextOver
                || nextOver >= 20) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prediction is locked or over is unavailable");
        }

        boolean exists = repository
                .existsByUserIdAndMatchIdAndInningsAndOverNumber(
                        user.getId(),
                        matchId,
                        request.innings(),
                        request.over()
                );

        if (exists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prediction already submitted");
        }

        Prediction prediction = new Prediction();

        prediction.setUserId(user.getId());
        prediction.setMatchId(matchId);
        prediction.setInnings(request.innings());
        prediction.setOverNumber(request.over());
        prediction.setBucket(request.bucket());

        return repository.save(prediction);
    }

    @Transactional
    public void settleOver(
            String matchId,
            int innings,
            int over,
            int actualRuns) {

        String actualBucket;

        if (actualRuns <= 5) {
            actualBucket = "0-5";
        } else if (actualRuns <= 10) {
            actualBucket = "6-10";
        } else {
            actualBucket = "11+";
        }

        var predictions = repository
                .findByMatchIdAndInningsAndOverNumberAndSettledFalse(
                        matchId, innings, over);

        for (Prediction prediction : predictions) {

            int difference = Math.abs(
                    bucketIndex(prediction.getBucket())
                            - bucketIndex(actualBucket)
            );

            int points = 0;

            if (difference == 0) {
                points = 10;
            } else if (difference == 1) {
                points = 3;
            }

            prediction.setPoints(points);
            prediction.setSettled(true);
        }

        repository.saveAll(predictions);
    }

    private int bucketIndex(String bucket) {

        return switch (bucket) {
            case "0-5" -> 0;
            case "6-10" -> 1;
            case "11+" -> 2;
            default -> throw new IllegalArgumentException(
                    "Invalid bucket");
        };
    }
}