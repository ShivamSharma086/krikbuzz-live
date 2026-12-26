package krikbuzz_live.ball;

import krikbuzz_live.match.Match;
import krikbuzz_live.match.MatchRepository;
import krikbuzz_live.prediction.PredictionService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Random;

@Service
public class BallService {

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;
    private final PredictionService predictionService;

    private final Random random = new Random();

    public BallService(
            BallRepository ballRepository,
            MatchRepository matchRepository,
            PredictionService predictionService) {

        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
        this.predictionService = predictionService;
    }

    @Transactional
    public synchronized Ball generateBall(String matchId) {

        Match match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() ->
                        new RuntimeException("Match not found"));

        long seq = ballRepository
                .findFirstByMatchIdOrderBySeqDesc(matchId)
                .map(ball -> ball.getSeq() + 1)
                .orElse(1L);

        int[] possibleRuns = {0, 1, 2, 3, 4, 6};

        int runs = possibleRuns[
                random.nextInt(possibleRuns.length)
                ];

        boolean wicket = random.nextInt(20) == 0;

        if (wicket) {
            runs = 0;
        }

        int innings = match.getCurrentInnings();
        int over = match.getLegalBalls() / 6;
        int ballNumber = match.getLegalBalls() % 6 + 1;

        Ball ball = new Ball();

        ball.setMatchId(matchId);
        ball.setSeq(seq);
        ball.setInnings(innings);
        ball.setOverNumber(over);
        ball.setBallNumber(ballNumber);
        ball.setBatsmanRuns(runs);
        ball.setExtraRuns(0);
        ball.setTotalRuns(runs);
        ball.setWicket(wicket);
        ball.setLegalDelivery(true);

        match.setTotalRuns(match.getTotalRuns() + runs);

        match.setLegalBalls(match.getLegalBalls() + 1);

        if (wicket) {
            match.setWickets(match.getWickets() + 1);
        }

        Ball savedBall = ballRepository.saveAndFlush(ball);

        boolean inningsComplete =
                match.getWickets() >= 10
                        || match.getLegalBalls() >= 120;

        // Settle predictions when the over or innings ends
        if (ballNumber == 6 || inningsComplete) {

            int overRuns = ballRepository
                    .findByMatchIdAndInningsAndOverNumber(
                            matchId, innings, over)
                    .stream()
                    .mapToInt(Ball::getTotalRuns)
                    .sum();

            predictionService.settleOver(
                    matchId,
                    innings,
                    over,
                    overRuns
            );
        }

        // Continue the always-live demo
        if (inningsComplete) {

            match.setCurrentInnings(innings + 1);
            match.setTotalRuns(0);
            match.setWickets(0);
            match.setLegalBalls(0);
        }

        matchRepository.save(match);

        return savedBall;
    }

    public List<Ball> getBalls(String matchId, long since) {

        return ballRepository
                .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                        matchId, since);
    }
}