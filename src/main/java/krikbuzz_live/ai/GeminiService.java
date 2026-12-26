package krikbuzz_live.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class GeminiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    @Value("${gemini.model}")
    private String model;

    private final ObjectMapper mapper = new ObjectMapper();

    private final AtomicLong blockedUntil = new AtomicLong(0);

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // Check API availability
    public boolean isAvailable() {

        return System.currentTimeMillis() >= blockedUntil.get();
    }

    // Generate Gemini response
    public String generateResponse(String prompt) {

        if (!isAvailable()) {

            throw new IllegalStateException(
                    "Gemini is temporarily in cooldown"
            );
        }

        try {

            if (apiKey == null || apiKey.isBlank()) {

                throw new IllegalStateException(
                        "Gemini API key is missing"
                );
            }

            String url = apiUrl + "/models/"
                    + model + ":generateContent";

            Map<String, Object> body = Map.of(
                    "contents", List.of(
                            Map.of(
                                    "parts", List.of(
                                            Map.of("text", prompt)
                                    )
                            )
                    )
            );

            String requestBody =
                    mapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey.trim())
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofString(
                            requestBody
                    ))
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println(
                    "Gemini Status: " + response.statusCode()
            );

            // Handle exhausted quota
            if (response.statusCode() == 429) {

                long retrySeconds = getRetryDelay(
                        response.body()
                );

                long retryTime = System.currentTimeMillis()
                        + retrySeconds * 1000;

                blockedUntil.accumulateAndGet(
                        retryTime,
                        Math::max
                );

                System.err.println(
                        "Gemini quota exhausted. Retry after "
                                + retrySeconds + " seconds."
                );

                throw new IllegalStateException(
                        "Gemini API quota exhausted"
                );
            }

            // Handle other API errors
            if (response.statusCode() != 200) {

                String errorBody = response.body()
                        .replace(apiKey.trim(), "[REDACTED]");

                System.err.println(
                        "Gemini Error: " + errorBody
                );

                throw new IllegalStateException(
                        "Gemini API returned HTTP "
                                + response.statusCode()
                );
            }

            JsonNode root = mapper.readTree(response.body());

            String answer = root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asText();

            if (answer.isBlank()) {

                throw new IllegalStateException(
                        "Gemini returned an empty response"
                );
            }

            return answer.trim();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "AI request interrupted", e
            );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "AI request failed: " + e.getMessage(), e
            );
        }
    }

    // Extract quota retry duration
    private long getRetryDelay(String responseBody) {

        try {

            JsonNode root = mapper.readTree(responseBody);

            JsonNode details = root.path("error")
                    .path("details");

            for (JsonNode detail : details) {

                String delay = detail.path("retryDelay")
                        .asText();

                if (delay.endsWith("s")) {

                    double seconds = Double.parseDouble(
                            delay.substring(
                                    0, delay.length() - 1
                            )
                    );

                    return Math.max(
                            60,
                            (long) Math.ceil(seconds)
                    );
                }
            }

        } catch (Exception e) {

            System.err.println(
                    "Unable to read Gemini retry duration"
            );
        }

        return 60;
    }
}