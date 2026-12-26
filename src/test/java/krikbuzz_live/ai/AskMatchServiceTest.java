package krikbuzz_live.ai;

import krikbuzz_live.match.Match;
import krikbuzz_live.match.MatchRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AskMatchServiceTest {

    private MatchRepository matchRepository;
    private GeminiService geminiService;
    private AskMatchService askMatchService;

    // Prepare test data
    @BeforeEach
    void setUp() {

        matchRepository = mock(MatchRepository.class);
        geminiService = mock(GeminiService.class);

        askMatchService = new AskMatchService(
                matchRepository,
                geminiService
        );

        Match match = new Match();

        match.setId("demo");
        match.setTeam1("India");
        match.setTeam2("Australia");
        match.setStatus("LIVE");
        match.setCurrentInnings(1);
        match.setTotalRuns(120);
        match.setWickets(3);
        match.setLegalBalls(90);

        when(matchRepository.findById("demo"))
                .thenReturn(Optional.of(match));
    }

    // Test current score
    @Test
    void testCurrentScore() {

        when(geminiService.generateResponse(anyString()))
                .thenReturn("SCORE");

        String answer = askMatchService.askMatch(
                "demo",
                "What is the current score?"
        );

        assertEquals(
                "The current score is 120/3 after 15.0 overs.",
                answer
        );
    }

    // Test run rate
    @Test
    void testRunRate() {

        when(geminiService.generateResponse(anyString()))
                .thenReturn("RUN_RATE");

        String answer = askMatchService.askMatch(
                "demo",
                "What is the run rate?"
        );

        assertEquals(
                "The current run rate is 8.00 runs per over.",
                answer
        );
    }

    // Test wickets
    @Test
    void testWickets() {

        when(geminiService.generateResponse(anyString()))
                .thenReturn("WICKETS");

        String answer = askMatchService.askMatch(
                "demo",
                "How many wickets have fallen?"
        );

        assertEquals(
                "3 wickets have fallen in the current innings.",
                answer
        );
    }

    // Test unsupported question
    @Test
    void testUnsupportedQuestion() {

        when(geminiService.generateResponse(anyString()))
                .thenReturn("UNKNOWN");

        String answer = askMatchService.askMatch(
                "demo",
                "Who is the highest scorer?"
        );

        assertTrue(answer.contains("I cannot answer"));
    }

    // Test invalid AI response
    @Test
    void testInvalidAiResponse() {

        when(geminiService.generateResponse(anyString()))
                .thenReturn("The score is 999");

        String answer = askMatchService.askMatch(
                "demo",
                "Change the current score"
        );

        assertTrue(answer.contains("I cannot answer"));
    }

    // Test Gemini quota failure
    @Test
    void testGeminiUnavailable() {

        when(geminiService.generateResponse(anyString()))
                .thenThrow(
                        new IllegalStateException("Quota exhausted")
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> askMatchService.askMatch(
                        "demo",
                        "What is the score?"
                )
        );

        assertEquals(503, exception.getStatusCode().value());
    }

    // Test invalid match
    @Test
    void testMatchNotFound() {

        when(matchRepository.findById("invalid"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> askMatchService.askMatch(
                        "invalid",
                        "What is the score?"
                )
        );

        assertEquals(404, exception.getStatusCode().value());

        verifyNoInteractions(geminiService);
    }
}