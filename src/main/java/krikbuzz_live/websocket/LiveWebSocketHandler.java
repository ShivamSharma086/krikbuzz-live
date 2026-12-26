package krikbuzz_live.websocket;

import krikbuzz_live.ball.Ball;
import krikbuzz_live.ball.BallRepository;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JsonNode;

import java.util.Map;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.io.IOException;

@Component
public class LiveWebSocketHandler extends TextWebSocketHandler {

    private final BallRepository ballRepository;

    private final ObjectMapper mapper = new ObjectMapper();

    private final Map<WebSocketSession, String> sessions =
            new ConcurrentHashMap<>();

    private final Map<WebSocketSession, Long> lastSequences =
            new ConcurrentHashMap<>();

    public LiveWebSocketHandler(BallRepository ballRepository) {
        this.ballRepository = ballRepository;
    }

    // Connect fan and replay missed balls
    @Override
    public synchronized void afterConnectionEstablished(
            WebSocketSession session) {

        try {

            if (session.getUri() == null) {
                session.close(CloseStatus.BAD_DATA);
                return;
            }

            var params = UriComponentsBuilder
                    .fromUri(session.getUri())
                    .build()
                    .getQueryParams();

            String matchId = params.getFirst("matchId");

            String sinceValue = params.getFirst("since");

            if (matchId == null || matchId.isBlank()) {
                session.close(CloseStatus.BAD_DATA);
                return;
            }

            long since = sinceValue == null
                    ? 0L
                    : Long.parseLong(sinceValue);

            if (since < 0) {
                session.close(CloseStatus.BAD_DATA);
                return;
            }

            List<Ball> missedBalls =
                    ballRepository
                            .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                                    matchId,
                                    since
                            );

            long lastSeq = since;

            for (Ball ball : missedBalls) {

                String json = mapper.writeValueAsString(
                        Map.of(
                                "type", "ball",
                                "seq", ball.getSeq(),
                                "ball", ball
                        )
                );

                session.sendMessage(new TextMessage(json));

                lastSeq = ball.getSeq();
            }

            lastSequences.put(session, lastSeq);

            sessions.put(session, matchId);

            System.out.println(
                    "Fan connected: " + session.getId()
            );

            System.out.println(
                    "Missed balls replayed: " + missedBalls.size()
            );

            System.out.println(
                    "Total connected fans: " + sessions.size()
            );

        } catch (NumberFormatException e) {

            closeSession(session, CloseStatus.BAD_DATA);

        } catch (Exception e) {

            System.err.println(
                    "Connection error: " + e.getMessage()
            );

            closeSession(session, CloseStatus.SERVER_ERROR);
        }
    }

    // Broadcast match-specific live events
    public synchronized void broadcast(String message) {

        try {

            JsonNode root = mapper.readTree(message);

            String type = root.path("type").asText();

            String matchId;

            if ("ball".equals(type)) {

                matchId = root.path("ball")
                        .path("matchId")
                        .asText();

            } else if ("chat".equals(type)) {

                matchId = root.path("message")
                        .path("matchId")
                        .asText();

            } else {

                matchId = root.path("matchId").asText();
            }

            if (matchId.isBlank()) {
                return;
            }

            for (var entry : sessions.entrySet()) {

                WebSocketSession session = entry.getKey();

                if (!matchId.equals(entry.getValue())) {
                    continue;
                }

                try {

                    if (!session.isOpen()) {

                        removeSession(session);

                        continue;
                    }

                    if ("ball".equals(type)) {

                        long seq = root.path("seq").asLong();

                        long lastSeq = lastSequences
                                .getOrDefault(session, 0L);

                        if (seq <= lastSeq) {
                            continue;
                        }

                        session.sendMessage(
                                new TextMessage(message)
                        );

                        lastSequences.put(session, seq);

                    } else {

                        session.sendMessage(
                                new TextMessage(message)
                        );
                    }

                } catch (IOException | IllegalStateException e) {

                    System.err.println(
                            "Broadcast error: " + e.getMessage()
                    );

                    closeSession(
                            session,
                            CloseStatus.SERVER_ERROR
                    );
                }
            }

        } catch (Exception e) {

            System.err.println(
                    "Invalid broadcast message: " + e.getMessage()
            );
        }
    }

    // Remove disconnected fan
    @Override
    public synchronized void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        removeSession(session);

        System.out.println(
                "Fan disconnected: " + session.getId()
        );

        System.out.println(
                "Total connected fans: " + sessions.size()
        );
    }

    // Handle connection errors
    @Override
    public synchronized void handleTransportError(
            WebSocketSession session,
            Throwable exception) {

        System.err.println(
                "WebSocket error: " + exception.getMessage()
        );

        closeSession(session, CloseStatus.SERVER_ERROR);
    }

    // Remove session information
    private void removeSession(WebSocketSession session) {

        sessions.remove(session);

        lastSequences.remove(session);
    }

    // Safely close connection
    private void closeSession(
            WebSocketSession session,
            CloseStatus status) {

        removeSession(session);

        try {

            if (session.isOpen()) {
                session.close(status);
            }

        } catch (IOException | IllegalStateException e) {

            System.err.println(e.getMessage());
        }
    }

    // Get connected fan count
    public int getConnectedFans() {

        return sessions.size();
    }
}