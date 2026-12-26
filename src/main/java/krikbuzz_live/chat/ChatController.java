package krikbuzz_live.chat;

import jakarta.validation.Valid;

import krikbuzz_live.websocket.LiveWebSocketHandler;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class ChatController {

    private final ChatService service;

    private final LiveWebSocketHandler webSocketHandler;

    private final ObjectMapper mapper = new ObjectMapper();

    public ChatController(
            ChatService service,
            LiveWebSocketHandler webSocketHandler) {

        this.service = service;
        this.webSocketHandler = webSocketHandler;
    }

    @PostMapping("/{id}/chat")
    public ChatMessage sendMessage(
            @PathVariable String id,
            @Valid @RequestBody ChatRequest request,
            Authentication authentication) {

        ChatMessage message = service.sendMessage(
                id,
                authentication.getName(),
                request
        );

        try {

            String json = mapper.writeValueAsString(
                    Map.of(
                            "type", "chat",
                            "message", message
                    )
            );

            webSocketHandler.broadcast(json);

        } catch (Exception e) {

            e.printStackTrace();
        }

        return message;
    }

    @GetMapping("/{id}/chat")
    public List<ChatMessage> getMessages(
            @PathVariable String id) {

        return service.getMessages(id);
    }
}