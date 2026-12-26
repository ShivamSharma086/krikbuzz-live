package krikbuzz_live.api;

import krikbuzz_live.leaderboard.LeaderboardController;
import krikbuzz_live.leaderboard.LeaderboardService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LeaderboardApiContractTest {

    private MockMvc mockMvc;
    private LeaderboardService leaderboardService;

    // Prepare test environment
    @BeforeEach
    void setUp() {

        leaderboardService = mock(LeaderboardService.class);

        mockMvc = MockMvcBuilders.standaloneSetup(
                new LeaderboardController(leaderboardService)
        ).build();
    }

    // Test leaderboard API response
    @Test
    void testLeaderboardResponse() throws Exception {

        when(leaderboardService.getLeaderboard("demo"))
                .thenReturn(List.of(
                        Map.of(
                                "rank", 1,
                                "userId", 1L,
                                "name", "Shivam",
                                "points", 23
                        ),
                        Map.of(
                                "rank", 2,
                                "userId", 2L,
                                "name", "Rahul",
                                "points", 13
                        )
                ));

        mockMvc.perform(get("/api/matches/demo/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].userId").value(1))
                .andExpect(jsonPath("$[0].name").value("Shivam"))
                .andExpect(jsonPath("$[0].points").value(23))
                .andExpect(jsonPath("$[1].rank").value(2))
                .andExpect(jsonPath("$[1].points").value(13));

        verify(leaderboardService).getLeaderboard("demo");
    }

    // Test empty leaderboard API
    @Test
    void testEmptyLeaderboardResponse() throws Exception {

        when(leaderboardService.getLeaderboard("demo"))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/matches/demo/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}