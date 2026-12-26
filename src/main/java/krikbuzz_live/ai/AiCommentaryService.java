package krikbuzz_live.ai;

import krikbuzz_live.ball.Ball;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AiCommentaryService {

    private final GeminiService geminiService;

    private final Map<String, String> commentaryCache =
            new ConcurrentHashMap<>();

    public AiCommentaryService(GeminiService geminiService) {

        this.geminiService = geminiService;
    }

    // Generate grounded commentary
    public String generateCommentary(Ball ball) {

        String delivery = ball.getOverNumber()
                + "." + ball.getBallNumber();

        List<String> options = getCommentaryOptions(ball);

        String fallback = options.get(0);

        String cacheKey = ball.getBatsmanRuns()
                + "-" + ball.getExtraRuns()
                + "-" + ball.getTotalRuns()
                + "-" + ball.isWicket()
                + "-" + ball.isLegalDelivery();

        String cached = commentaryCache.get(cacheKey);

        if (cached != null) {

            return delivery + ": " + cached;
        }

        if (!geminiService.isAvailable()) {

            return delivery + ": " + fallback;
        }

        try {

            String commentary = commentaryCache.computeIfAbsent(
                    cacheKey,
                    key -> selectCommentary(options)
            );

            return delivery + ": " + commentary;

        } catch (Exception e) {

            System.err.println(
                    "AI commentary unavailable: " + e.getMessage()
            );

            return delivery + ": " + fallback;
        }
    }

    // Select verified commentary using Gemini
    private String selectCommentary(List<String> options) {

        String prompt = """
                You are a cricket commentator.

                Select the best commentary from these
                verified options:

                1. %s
                2. %s
                3. %s

                Return only 1, 2 or 3.
                Do not generate additional information.
                """.formatted(
                options.get(0),
                options.get(1),
                options.get(2)
        );

        String response = geminiService
                .generateResponse(prompt)
                .trim();

        return switch (response) {

            case "1" -> options.get(0);

            case "2" -> options.get(1);

            case "3" -> options.get(2);

            default -> throw new IllegalStateException(
                    "Invalid AI commentary selection"
            );
        };
    }

    // Create factually correct commentary options
    private List<String> getCommentaryOptions(Ball ball) {

        int runs = ball.getTotalRuns();

        if (ball.isWicket()) {

            return List.of(
                    "Wicket! " + runs + " runs added.",
                    "A wicket falls with " + runs + " runs added.",
                    "Another wicket! Runs from delivery: " + runs + "."
            );
        }

        if (ball.getExtraRuns() > 0) {

            return List.of(
                    runs + " runs including extras.",
                    "Extras included, " + runs + " runs added.",
                    "The delivery adds " + runs + " runs including extras."
            );
        }

        if (!ball.isLegalDelivery()) {

            return List.of(
                    "Illegal delivery. " + runs + " runs added.",
                    "An illegal delivery adds " + runs + " runs.",
                    "Runs from the illegal delivery: " + runs + "."
            );
        }

        return switch (runs) {

            case 0 -> List.of(
                    "Dot ball. No runs scored.",
                    "No runs from this delivery.",
                    "A scoreless delivery."
            );

            case 1 -> List.of(
                    "One run added.",
                    "A single from this delivery.",
                    "The score increases by one."
            );

            case 2 -> List.of(
                    "Two runs added.",
                    "Two runs from this delivery.",
                    "The score increases by two."
            );

            case 3 -> List.of(
                    "Three runs added.",
                    "Three runs from this delivery.",
                    "The score increases by three."
            );

            case 4 -> List.of(
                    "Four runs scored!",
                    "Four runs from this delivery!",
                    "The score increases by four."
            );

            case 6 -> List.of(
                    "Six runs scored!",
                    "Six runs from this delivery!",
                    "The score increases by six."
            );

            default -> List.of(
                    runs + " runs scored.",
                    runs + " runs from this delivery.",
                    "The score increases by " + runs + "."
            );
        };
    }
}