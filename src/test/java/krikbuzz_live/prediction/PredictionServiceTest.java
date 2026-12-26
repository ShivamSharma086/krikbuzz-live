package krikbuzz_live.prediction;

import krikbuzz_live.auth.User;
import krikbuzz_live.auth.UserRepository;
import krikbuzz_live.match.Match;
import krikbuzz_live.match.MatchRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PredictionServiceTest {

    private PredictionRepository repository;
    private MatchRepository matchRepository;
    private UserRepository userRepository;
    private PredictionService predictionService;
    private Match match;
    private User user;

    // Prepare test data
    @BeforeEach
    void setUp() {

        repository = mock(PredictionRepository.class);
        matchRepository = mock(MatchRepository.class);
        userRepository = mock(UserRepository.class);

        predictionService = new PredictionService(
                repository,
                matchRepository,
                userRepository
        );

        match = new Match();
        match.setId("demo");
        match.setStatus("LIVE");
        match.setCurrentInnings(1);
        match.setLegalBalls(12);

        user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");

        when(matchRepository.findByIdForUpdate("demo"))
                .thenReturn(Optional.of(match));

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
    }

    // Test valid prediction
    @Test
    void testValidPrediction() {

        PredictionRequest request =
                new PredictionRequest(1, 2, "6-10");

        when(repository.save(any(Prediction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Prediction result = predictionService.submitPrediction(
                "demo",
                "test@example.com",
                request
        );

        assertEquals("demo", result.getMatchId());
        assertEquals(1L, result.getUserId());
        assertEquals(1, result.getInnings());
        assertEquals(2, result.getOverNumber());
        assertEquals("6-10", result.getBucket());

        verify(repository).save(any(Prediction.class));
    }

    // Test duplicate prediction
    @Test
    void testDuplicatePrediction() {

        PredictionRequest request =
                new PredictionRequest(1, 2, "6-10");

        when(repository
                .existsByUserIdAndMatchIdAndInningsAndOverNumber(
                        1L, "demo", 1, 2))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> predictionService.submitPrediction(
                        "demo",
                        "test@example.com",
                        request
                )
        );

        assertEquals(409, exception.getStatusCode().value());

        verify(repository, never()).save(any(Prediction.class));
    }

    // Test late prediction
    @Test
    void testLatePrediction() {

        match.setLegalBalls(13);

        PredictionRequest request =
                new PredictionRequest(1, 2, "6-10");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> predictionService.submitPrediction(
                        "demo",
                        "test@example.com",
                        request
                )
        );

        assertEquals(409, exception.getStatusCode().value());

        verify(repository, never()).save(any(Prediction.class));
    }

    // Test exact prediction
    @Test
    void testExactPrediction() {

        Prediction prediction = new Prediction();
        prediction.setBucket("6-10");

        when(repository
                .findByMatchIdAndInningsAndOverNumberAndSettledFalse(
                        "demo", 1, 2))
                .thenReturn(List.of(prediction));

        predictionService.settleOver("demo", 1, 2, 8);

        assertEquals(10, prediction.getPoints());
        assertTrue(prediction.isSettled());

        verify(repository).saveAll(List.of(prediction));
    }

    // Test adjacent prediction
    @Test
    void testAdjacentPrediction() {

        Prediction prediction = new Prediction();
        prediction.setBucket("0-5");

        when(repository
                .findByMatchIdAndInningsAndOverNumberAndSettledFalse(
                        "demo", 1, 2))
                .thenReturn(List.of(prediction));

        predictionService.settleOver("demo", 1, 2, 8);

        assertEquals(3, prediction.getPoints());
        assertTrue(prediction.isSettled());

        verify(repository).saveAll(List.of(prediction));
    }

    // Test incorrect prediction
    @Test
    void testIncorrectPrediction() {

        Prediction prediction = new Prediction();
        prediction.setBucket("0-5");

        when(repository
                .findByMatchIdAndInningsAndOverNumberAndSettledFalse(
                        "demo", 1, 2))
                .thenReturn(List.of(prediction));

        predictionService.settleOver("demo", 1, 2, 15);

        assertEquals(0, prediction.getPoints());
        assertTrue(prediction.isSettled());

        verify(repository).saveAll(List.of(prediction));
    }

    // Test invalid match
    @Test
    void testMatchNotFound() {

        when(matchRepository.findByIdForUpdate("invalid"))
                .thenReturn(Optional.empty());

        PredictionRequest request =
                new PredictionRequest(1, 2, "6-10");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> predictionService.submitPrediction(
                        "invalid",
                        "test@example.com",
                        request
                )
        );

        assertEquals(404, exception.getStatusCode().value());
    }
}