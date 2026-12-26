package krikbuzz_live.leaderboard;

import krikbuzz_live.auth.User;
import krikbuzz_live.auth.UserRepository;
import krikbuzz_live.prediction.Prediction;
import krikbuzz_live.prediction.PredictionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LeaderboardServiceTest {

    private PredictionRepository predictionRepository;
    private UserRepository userRepository;
    private LeaderboardService leaderboardService;

    // Prepare test environment
    @BeforeEach
    void setUp() {

        predictionRepository = mock(PredictionRepository.class);
        userRepository = mock(UserRepository.class);

        leaderboardService = new LeaderboardService(
                predictionRepository,
                userRepository
        );
    }

    // Create sample prediction
    private Prediction createPrediction(Long userId, int points) {

        Prediction prediction = new Prediction();

        prediction.setUserId(userId);
        prediction.setMatchId("demo");
        prediction.setPoints(points);
        prediction.setSettled(true);

        return prediction;
    }

    // Create sample user
    private void createUser(Long id, String name) {

        User user = new User();

        user.setId(id);
        user.setName(name);

        when(userRepository.findById(id))
                .thenReturn(Optional.of(user));
    }

    // Test empty leaderboard
    @Test
    void testEmptyLeaderboard() {

        when(predictionRepository.findByMatchIdAndSettledTrue("demo"))
                .thenReturn(List.of());

        var result = leaderboardService.getLeaderboard("demo");

        assertTrue(result.isEmpty());

        verifyNoInteractions(userRepository);
    }

    // Test single user ranking
    @Test
    void testSingleUser() {

        createUser(1L, "Shivam");

        when(predictionRepository.findByMatchIdAndSettledTrue("demo"))
                .thenReturn(List.of(
                        createPrediction(1L, 10)
                ));

        var result = leaderboardService.getLeaderboard("demo");

        assertEquals(1, result.size());
        assertEquals(1, result.get(0).get("rank"));
        assertEquals(1L, result.get(0).get("userId"));
        assertEquals("Shivam", result.get(0).get("name"));
        assertEquals(10, result.get(0).get("points"));
    }

    // Test total points aggregation
    @Test
    void testPointsAggregation() {

        createUser(1L, "Shivam");

        when(predictionRepository.findByMatchIdAndSettledTrue("demo"))
                .thenReturn(List.of(
                        createPrediction(1L, 10),
                        createPrediction(1L, 3),
                        createPrediction(1L, 10),
                        createPrediction(1L, 0)
                ));

        var result = leaderboardService.getLeaderboard("demo");

        assertEquals(1, result.size());
        assertEquals(23, result.get(0).get("points"));
    }

    // Test descending ranking
    @Test
    void testLeaderboardRanking() {

        createUser(1L, "Shivam");
        createUser(2L, "Rahul");
        createUser(3L, "Aman");

        when(predictionRepository.findByMatchIdAndSettledTrue("demo"))
                .thenReturn(List.of(
                        createPrediction(1L, 3),
                        createPrediction(2L, 10),
                        createPrediction(3L, 0)
                ));

        List<Map<String, Object>> result =
                leaderboardService.getLeaderboard("demo");

        assertEquals(3, result.size());

        assertEquals("Rahul", result.get(0).get("name"));
        assertEquals(1, result.get(0).get("rank"));

        assertEquals("Shivam", result.get(1).get("name"));
        assertEquals(2, result.get(1).get("rank"));

        assertEquals("Aman", result.get(2).get("name"));
        assertEquals(3, result.get(2).get("rank"));
    }

    // Test tied points ranking
    @Test
    void testTieRanking() {

        createUser(1L, "Shivam");
        createUser(2L, "Rahul");

        when(predictionRepository.findByMatchIdAndSettledTrue("demo"))
                .thenReturn(List.of(
                        createPrediction(2L, 10),
                        createPrediction(1L, 10)
                ));

        var result = leaderboardService.getLeaderboard("demo");

        assertEquals(1L, result.get(0).get("userId"));
        assertEquals(2L, result.get(1).get("userId"));

        assertEquals(1, result.get(0).get("rank"));
        assertEquals(2, result.get(1).get("rank"));
    }

    // Test missing user fallback
    @Test
    void testUnknownUser() {

        when(predictionRepository.findByMatchIdAndSettledTrue("demo"))
                .thenReturn(List.of(
                        createPrediction(99L, 10)
                ));

        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        var result = leaderboardService.getLeaderboard("demo");

        assertEquals("Unknown Fan", result.get(0).get("name"));
        assertEquals(10, result.get(0).get("points"));
    }
}