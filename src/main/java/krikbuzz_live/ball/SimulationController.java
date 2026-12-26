package krikbuzz_live.ball;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class SimulationController {

    private final BallSimulator ballSimulator;

    public SimulationController(BallSimulator ballSimulator) {
        this.ballSimulator = ballSimulator;
    }

    // Admin-only simulation API

    @PostMapping("/{id}/simulate")
    public Map<String, Object> simulate(
            @PathVariable("id") String matchId) {

        Ball ball = ballSimulator.simulateMatchBall(matchId);

        return Map.of(
                "status", "success",
                "message", "Ball simulated successfully",
                "ball", ball
        );
    }
}