package krikbuzz_live.prediction;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/matches")
public class PredictionController {

    private final PredictionService service;

    public PredictionController(PredictionService service) {
        this.service = service;
    }

    @PostMapping("/{id}/predictions")
    public Prediction predict(
            @PathVariable String id,
            @Valid @RequestBody PredictionRequest request,
            Authentication authentication) {

        return service.submitPrediction(
                id,
                authentication.getName(),
                request
        );
    }
}