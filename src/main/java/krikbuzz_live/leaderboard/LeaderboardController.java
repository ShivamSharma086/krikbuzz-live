package krikbuzz_live.leaderboard;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class LeaderboardController {

    private final LeaderboardService service;

    public LeaderboardController(LeaderboardService service) {
        this.service = service;
    }

    @GetMapping("/{id}/leaderboard")
    public List<Map<String, Object>> leaderboard(
            @PathVariable String id) {

        return service.getLeaderboard(id);
    }
}