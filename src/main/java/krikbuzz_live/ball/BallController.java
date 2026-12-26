package krikbuzz_live.ball;

import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class BallController {

    private final BallService ballService;

    public BallController(BallService ballService) {
        this.ballService = ballService;
    }

    @GetMapping("/{id}/balls")
    public Map<String, List<Ball>> getBalls(
            @PathVariable String id,
            @RequestParam(defaultValue = "0") long since) {

        return Map.of("balls",
                ballService.getBalls(id, since));
    }
}