package krikbuzz_live.ai;

import krikbuzz_live.ball.Ball;
import krikbuzz_live.websocket.LiveWebSocketHandler;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Service
public class AiCommentaryPublisher {

    private final AiCommentaryService commentaryService;

    private final LiveWebSocketHandler webSocketHandler;

    private final ObjectMapper mapper = new ObjectMapper();

    public AiCommentaryPublisher(
            AiCommentaryService commentaryService,
            LiveWebSocketHandler webSocketHandler) {

        this.commentaryService = commentaryService;
        this.webSocketHandler = webSocketHandler;
    }

    @Async("commentaryExecutor")
    public void publishCommentary(Ball ball) {

        try {

            String commentary =
                    commentaryService.generateCommentary(ball);

            String json = mapper.writeValueAsString(

                    Map.of(
                            "type", "commentary",
                            "matchId", ball.getMatchId(),
                            "seq", ball.getSeq(),
                            "commentary", commentary
                    )
            );

            webSocketHandler.broadcast(json);

            System.out.println(
                    "AI Commentary: " + commentary
            );

        } catch (Exception e) {

            System.err.println(
                    "AI commentary failed: " + e.getMessage()
            );
        }
    }
}