package krikbuzz_live.api;

import krikbuzz_live.HealthController;
import krikbuzz_live.match.Match;
import krikbuzz_live.match.MatchController;
import krikbuzz_live.match.MatchService;
import krikbuzz_live.ball.Ball;
import krikbuzz_live.ball.BallController;
import krikbuzz_live.ball.BallService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MatchApiContractTest {

    private MockMvc mockMvc;
    private MatchService matchService;
    private BallService ballService;
    private Match match;

    // Prepare test environment
    @BeforeEach
    void setUp() {

        matchService = mock(MatchService.class);
        ballService = mock(BallService.class);

        mockMvc = MockMvcBuilders.standaloneSetup(
                new HealthController(),
                new MatchController(matchService),
                new BallController(ballService)
        ).build();

        match = new Match();

        match.setId("demo");
        match.setTeam1("India");
        match.setTeam2("Australia");
        match.setStatus("LIVE");
        match.setCurrentInnings(1);
        match.setTotalRuns(120);
        match.setWickets(3);
        match.setLegalBalls(90);
    }

    // Test server health
    @Test
    void testHealth() throws Exception {

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    // Test match list
    @Test
    void testGetAllMatches() throws Exception {

        when(matchService.getAllMatches())
                .thenReturn(List.of(match));

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("demo"))
                .andExpect(jsonPath("$[0].team1").value("India"))
                .andExpect(jsonPath("$[0].team2").value("Australia"))
                .andExpect(jsonPath("$[0].status").value("LIVE"));
    }

    // Test scoreboard details
    @Test
    void testGetMatch() throws Exception {

        when(matchService.getMatch("demo"))
                .thenReturn(match);

        mockMvc.perform(get("/api/matches/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("demo"))
                .andExpect(jsonPath("$.currentInnings").value(1))
                .andExpect(jsonPath("$.totalRuns").value(120))
                .andExpect(jsonPath("$.wickets").value(3))
                .andExpect(jsonPath("$.legalBalls").value(90))
                .andExpect(jsonPath("$.status").value("LIVE"));
    }

    // Test invalid match
    @Test
    void testMatchNotFound() throws Exception {

        when(matchService.getMatch("invalid"))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Match not found"
                ));

        mockMvc.perform(get("/api/matches/invalid"))
                .andExpect(status().isNotFound());
    }

    // Test empty match list
    @Test
    void testEmptyMatchList() throws Exception {

        when(matchService.getAllMatches())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // Test ball history
    @Test
    void testGetBalls() throws Exception {

        Ball ball = new Ball();

        ball.setMatchId("demo");
        ball.setSeq(1L);
        ball.setInnings(1);
        ball.setOverNumber(0);
        ball.setBallNumber(1);
        ball.setBatsmanRuns(4);
        ball.setTotalRuns(4);
        ball.setWicket(false);
        ball.setLegalDelivery(true);

        when(ballService.getBalls("demo", 0L))
                .thenReturn(List.of(ball));

        mockMvc.perform(get("/api/matches/demo/balls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(1))
                .andExpect(jsonPath("$.balls[0].seq").value(1))
                .andExpect(jsonPath("$.balls[0].matchId").value("demo"))
                .andExpect(jsonPath("$.balls[0].totalRuns").value(4))
                .andExpect(jsonPath("$.balls[0].wicket").value(false))
                .andExpect(jsonPath("$.balls[0].legalDelivery").value(true));

        verify(ballService).getBalls("demo", 0L);
    }

    // Test missed ball retrieval
    @Test
    void testGetBallsSince() throws Exception {

        Ball firstBall = new Ball();
        firstBall.setMatchId("demo");
        firstBall.setSeq(101L);

        Ball secondBall = new Ball();
        secondBall.setMatchId("demo");
        secondBall.setSeq(102L);

        when(ballService.getBalls("demo", 100L))
                .thenReturn(List.of(firstBall, secondBall));

        mockMvc.perform(get("/api/matches/demo/balls")
                        .param("since", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(2))
                .andExpect(jsonPath("$.balls[0].seq").value(101))
                .andExpect(jsonPath("$.balls[1].seq").value(102));

        verify(ballService).getBalls("demo", 100L);
    }

    // Test empty ball history
    @Test
    void testEmptyBallHistory() throws Exception {

        when(ballService.getBalls("demo", 100L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/matches/demo/balls")
                        .param("since", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(0));
    }
}