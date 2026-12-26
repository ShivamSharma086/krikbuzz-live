package krikbuzz_live.ball;

import krikbuzz_live.match.Match;
import krikbuzz_live.match.MatchRepository;
import krikbuzz_live.prediction.PredictionService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BallServiceTest {

    private BallRepository ballRepository;
    private MatchRepository matchRepository;
    private PredictionService predictionService;
    private BallService ballService;
    private Match match;
    private Random random;

    // Prepare test data
    @BeforeEach
    void setUp() {

        ballRepository = mock(BallRepository.class);
        matchRepository = mock(MatchRepository.class);
        predictionService = mock(PredictionService.class);
        random = mock(Random.class);

        ballService = new BallService(
                ballRepository,
                matchRepository,
                predictionService
        );

        ReflectionTestUtils.setField(
                ballService, "random", random
        );

        match = new Match();
        match.setId("demo");
        match.setStatus("LIVE");
        match.setCurrentInnings(1);
        match.setTotalRuns(20);
        match.setWickets(1);
        match.setLegalBalls(12);

        when(matchRepository.findByIdForUpdate("demo"))
                .thenReturn(Optional.of(match));

        when(ballRepository
                .findFirstByMatchIdOrderBySeqDesc("demo"))
                .thenReturn(Optional.empty());

        when(ballRepository.saveAndFlush(any(Ball.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(random.nextInt(6)).thenReturn(4);
        when(random.nextInt(20)).thenReturn(1);
    }

    // Test ball generation
    @Test
    void testGenerateBall() {

        Ball ball = ballService.generateBall("demo");

        assertNotNull(ball);
        assertEquals("demo", ball.getMatchId());
        assertEquals(1, ball.getInnings());
        assertEquals(2, ball.getOverNumber());
        assertEquals(1, ball.getBallNumber());
        assertEquals(4, ball.getTotalRuns());
        assertTrue(ball.isLegalDelivery());

        verify(ballRepository).saveAndFlush(any(Ball.class));
        verify(matchRepository).save(match);
    }

    // Test first sequence number
    @Test
    void testFirstSequence() {

        Ball ball = ballService.generateBall("demo");

        assertEquals(1L, ball.getSeq());
    }

    // Test increasing sequence number
    @Test
    void testSequenceIncrement() {

        Ball previousBall = new Ball();
        previousBall.setSeq(100L);

        when(ballRepository
                .findFirstByMatchIdOrderBySeqDesc("demo"))
                .thenReturn(Optional.of(previousBall));

        Ball ball = ballService.generateBall("demo");

        assertEquals(101L, ball.getSeq());
    }

    // Test score calculation
    @Test
    void testScoreUpdate() {

        Ball ball = ballService.generateBall("demo");

        assertEquals(4, ball.getBatsmanRuns());
        assertEquals(0, ball.getExtraRuns());
        assertEquals(24, match.getTotalRuns());
        assertEquals(1, match.getWickets());
    }

    // Test wicket calculation
    @Test
    void testWicketUpdate() {

        when(random.nextInt(20)).thenReturn(0);

        Ball ball = ballService.generateBall("demo");

        assertTrue(ball.isWicket());
        assertEquals(0, ball.getTotalRuns());
        assertEquals(2, match.getWickets());
        assertEquals(20, match.getTotalRuns());
    }

    // Test legal delivery count
    @Test
    void testLegalBallUpdate() {

        Ball ball = ballService.generateBall("demo");

        assertTrue(ball.isLegalDelivery());
        assertEquals(13, match.getLegalBalls());

        verifyNoInteractions(predictionService);
    }

    // Test over completion
    @Test
    void testOverCompletion() {

        match.setLegalBalls(17);

        Ball previousBall = new Ball();
        previousBall.setTotalRuns(6);

        when(ballRepository
                .findByMatchIdAndInningsAndOverNumber(
                        "demo", 1, 2))
                .thenAnswer(invocation -> {

                    Ball finalBall = new Ball();
                    finalBall.setTotalRuns(4);

                    return List.of(previousBall, finalBall);
                });

        Ball ball = ballService.generateBall("demo");

        assertEquals(6, ball.getBallNumber());
        assertEquals(18, match.getLegalBalls());

        verify(predictionService)
                .settleOver("demo", 1, 2, 10);
    }

    // Test innings completion after 20 overs
    @Test
    void testInningsCompletion() {

        match.setLegalBalls(119);
        match.setTotalRuns(150);

        Ball finalBall = new Ball();
        finalBall.setTotalRuns(4);

        when(ballRepository
                .findByMatchIdAndInningsAndOverNumber(
                        "demo", 1, 19))
                .thenReturn(List.of(finalBall));

        Ball ball = ballService.generateBall("demo");

        assertEquals(1, ball.getInnings());
        assertEquals(19, ball.getOverNumber());
        assertEquals(6, ball.getBallNumber());

        assertEquals(2, match.getCurrentInnings());
        assertEquals(0, match.getTotalRuns());
        assertEquals(0, match.getWickets());
        assertEquals(0, match.getLegalBalls());

        verify(predictionService)
                .settleOver("demo", 1, 19, 4);
    }

    // Test innings completion after 10 wickets
    @Test
    void testAllOut() {

        match.setWickets(9);

        when(random.nextInt(20)).thenReturn(0);

        Ball wicketBall = new Ball();
        wicketBall.setTotalRuns(0);

        when(ballRepository
                .findByMatchIdAndInningsAndOverNumber(
                        "demo", 1, 2))
                .thenReturn(List.of(wicketBall));

        Ball ball = ballService.generateBall("demo");

        assertTrue(ball.isWicket());

        assertEquals(2, match.getCurrentInnings());
        assertEquals(0, match.getWickets());
        assertEquals(0, match.getTotalRuns());
        assertEquals(0, match.getLegalBalls());

        verify(predictionService)
                .settleOver("demo", 1, 2, 0);
    }

    // Test invalid match
    @Test
    void testMatchNotFound() {

        when(matchRepository.findByIdForUpdate("invalid"))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> ballService.generateBall("invalid")
        );

        assertEquals(
                "Match not found",
                exception.getMessage()
        );

        verifyNoInteractions(ballRepository);
    }

    // Test missed ball retrieval
    @Test
    void testGetBalls() {

        Ball firstBall = new Ball();
        firstBall.setSeq(101L);

        Ball secondBall = new Ball();
        secondBall.setSeq(102L);

        when(ballRepository
                .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                        "demo", 100L))
                .thenReturn(List.of(firstBall, secondBall));

        List<Ball> balls = ballService.getBalls(
                "demo", 100L
        );

        assertEquals(2, balls.size());
        assertEquals(101L, balls.get(0).getSeq());
        assertEquals(102L, balls.get(1).getSeq());
    }
}