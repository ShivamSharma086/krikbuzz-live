package krikbuzz_live.websocket;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class WebSocketLoadTest {

    private static final int CLIENTS = 50;

    private static final int TEST_SECONDS = 20;

    private static final ObjectMapper mapper =
            new ObjectMapper();

    // Test 50 simultaneous WebSocket clients
    @Test
    void test50Clients() throws Exception {

        HttpClient client = HttpClient.newHttpClient();

        List<WebSocket> sockets = new ArrayList<>();

        List<CompletableFuture<WebSocket>> connections =
                new ArrayList<>();

        Map<Long, Map<Integer, Long>> deliveries =
                new ConcurrentHashMap<>();

        CountDownLatch start = new CountDownLatch(1);

        try {

            for (int i = 0; i < CLIENTS; i++) {

                final int clientId = i;

                var connection = client.newWebSocketBuilder()
                        .buildAsync(
                                URI.create(
                                        "ws://localhost:8080/ws?matchId=demo&since=0"
                                ),
                                new WebSocket.Listener() {

                                    private final StringBuilder buffer =
                                            new StringBuilder();

                                    @Override
                                    public void onOpen(WebSocket socket) {

                                        socket.request(1);
                                    }

                                    @Override
                                    public CompletionStage<?> onText(
                                            WebSocket socket,
                                            CharSequence data,
                                            boolean last) {

                                        buffer.append(data);

                                        if (last) {

                                            try {

                                                var json = mapper.readTree(
                                                        buffer.toString()
                                                );

                                                if (start.getCount() == 0
                                                        && "ball".equals(
                                                        json.path("type").asText())) {

                                                    long seq = json.path("seq")
                                                            .asLong();

                                                    deliveries
                                                            .computeIfAbsent(
                                                                    seq,
                                                                    key -> new ConcurrentHashMap<>()
                                                            )
                                                            .putIfAbsent(
                                                                    clientId,
                                                                    System.nanoTime()
                                                            );
                                                }

                                            } catch (Exception e) {

                                                System.err.println(
                                                        e.getMessage()
                                                );
                                            }

                                            buffer.setLength(0);
                                        }

                                        socket.request(1);

                                        return CompletableFuture
                                                .completedFuture(null);
                                    }
                                }
                        );

                connections.add(connection);
            }

            CompletableFuture.allOf(
                    connections.toArray(new CompletableFuture[0])
            ).get(60, TimeUnit.SECONDS);

            for (var connection : connections) {

                sockets.add(connection.join());
            }

            System.out.println(
                    "Connected clients: " + sockets.size()
            );

            assertEquals(CLIENTS, sockets.size());

            Thread.sleep(5000);

            start.countDown();

            Thread.sleep(TEST_SECONDS * 1000L);

            int completeBalls = 0;

            long maximumSpread = 0;

            for (var entry : deliveries.entrySet()) {

                var received = entry.getValue();

                if (received.size() == CLIENTS) {

                    completeBalls++;

                    long first = received.values()
                            .stream()
                            .mapToLong(Long::longValue)
                            .min()
                            .orElse(0);

                    long last = received.values()
                            .stream()
                            .mapToLong(Long::longValue)
                            .max()
                            .orElse(0);

                    long spread = TimeUnit.NANOSECONDS
                            .toMillis(last - first);

                    maximumSpread = Math.max(
                            maximumSpread,
                            spread
                    );

                    System.out.println(
                            "Ball " + entry.getKey()
                                    + " | Clients: " + received.size()
                                    + " | Delivery spread: "
                                    + spread + " ms"
                    );
                }
            }

            System.out.println(
                    "Complete ball deliveries: " + completeBalls
            );

            System.out.println(
                    "Maximum delivery spread: "
                            + maximumSpread + " ms"
            );

            assertTrue(
                    completeBalls >= 3,
                    "Not enough balls reached all 50 clients"
            );

            assertTrue(
                    maximumSpread <= 1000,
                    "Delivery spread exceeded one second"
            );

        } finally {

            for (var connection : connections) {

                connection.thenAccept(WebSocket::abort);
            }

            client.close();
        }
    }
}