package krikbuzz_live.ball;

import krikbuzz_live.ai.AiCommentaryPublisher;
import krikbuzz_live.match.MatchRepository;
import krikbuzz_live.websocket.LiveWebSocketHandler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Component
public class BallSimulator {

    private final BallService ballService;
    private final MatchRepository matchRepository;
    private final LiveWebSocketHandler webSocketHandler;
    private final AiCommentaryPublisher commentaryPublisher;

    private final ObjectMapper mapper = new ObjectMapper();

    public BallSimulator(
            BallService ballService,
            MatchRepository matchRepository,
            LiveWebSocketHandler webSocketHandler,
            AiCommentaryPublisher commentaryPublisher) {

        this.ballService = ballService;
        this.matchRepository = matchRepository;
        this.webSocketHandler = webSocketHandler;
        this.commentaryPublisher = commentaryPublisher;
    }

    // Automatic ball simulation

    @Scheduled(fixedRate = 3000)
    public void simulateBall() {

        try {
            if (matchRepository.existsById("demo")) {
                simulateMatchBall("demo");
            }
        } catch (Exception e) {
            System.err.println("Simulation error: " + e.getMessage());
        }
    }

    // Manual ball simulation

    public synchronized Ball simulateMatchBall(String matchId) {

        if (!matchRepository.existsById(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }

        Ball ball = ballService.generateBall(matchId);

        try {
            String json = mapper.writeValueAsString(
                    Map.of(
                            "type", "ball",
                            "seq", ball.getSeq(),
                            "ball", ball
                    )
            );

            webSocketHandler.broadcast(json);

        } catch (Exception e) {
            System.err.println("Broadcast error: " + e.getMessage());
        }

        commentaryPublisher.publishCommentary(ball);

        return ball;
    }
}