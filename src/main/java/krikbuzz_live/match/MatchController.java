package krikbuzz_live.match;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService service;

    public MatchController(MatchService service) {
        this.service = service;
    }

    @PostMapping
    public Match createMatch(@RequestBody Match match) {
        return service.createMatch(match);
    }

    @GetMapping
    public List<Match> getAllMatches() {
        return service.getAllMatches();
    }

    @GetMapping("/{id}")
    public Match getMatch(@PathVariable String id) {
        return service.getMatch(id);
    }
}