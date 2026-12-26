package krikbuzz_live.ai;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class AskMatchController {

    private final AskMatchService askMatchService;

    public AskMatchController(AskMatchService askMatchService) {
        this.askMatchService = askMatchService;
    }

    // Ask the match endpoint

    @PostMapping(
            value = "/{id}/ask",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, String> askMatch(
            @PathVariable("id") String matchId,
            @Valid @RequestBody AskRequest request) {

        String answer = askMatchService.askMatch(
                matchId,
                request.question()
        );

        return Map.of("answer", answer);
    }
}