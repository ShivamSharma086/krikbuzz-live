package krikbuzz_live.ai;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final GeminiService geminiService;

    public AiController(GeminiService geminiService) {

        this.geminiService = geminiService;
    }

    @GetMapping("/test")
    public Map<String, String> testAI() {

        try {

            System.out.println(
                    "Testing Gemini AI connection..."
            );

            String answer = geminiService.generateResponse(
                    "Explain cricket in two short sentences."
            );

            return Map.of(
                    "status", "success",
                    "answer", answer
            );

        } catch (Exception e) {

            System.err.println(
                    "Gemini AI connection failed"
            );

            e.printStackTrace();

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Gemini connection failed"
            );
        }
    }
}