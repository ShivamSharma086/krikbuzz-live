package krikbuzz_live.chat;

import krikbuzz_live.ai.AiModerationService;
import krikbuzz_live.auth.User;
import krikbuzz_live.auth.UserRepository;
import krikbuzz_live.match.MatchRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatService {

    private final ChatRepository repository;

    private final UserRepository userRepository;

    private final MatchRepository matchRepository;

    private final AiModerationService moderationService;

    private final Map<Long, Deque<Long>> messageHistory =
            new ConcurrentHashMap<>();


    public ChatService(
            ChatRepository repository,
            UserRepository userRepository,
            MatchRepository matchRepository,
            AiModerationService moderationService) {

        this.repository = repository;
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.moderationService = moderationService;
    }


    // Send chat message

    public ChatMessage sendMessage(
            String matchId,
            String email,
            ChatRequest request) {

        // Check match

        if (!matchRepository.existsById(matchId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }


        // Check user

        User user = userRepository.findByEmail(email)

                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "User not found"
                        )
                );


        // Check message rate limit

        checkRateLimit(user.getId());


        String text = request.text().trim();


        // AI moderation

        boolean safe;

        try {

            safe = moderationService.isMessageSafe(text);

        } catch (Exception e) {

            System.err.println(
                    "AI moderation failed: " + e.getMessage()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Chat moderation temporarily unavailable"
            );
        }


        // Reject abusive messages

        if (!safe) {

            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Message contains inappropriate content"
            );
        }


        // Save safe message

        ChatMessage message = new ChatMessage();

        message.setMatchId(matchId);

        message.setUserId(user.getId());

        message.setSenderName(user.getName());

        message.setText(text);

        return repository.save(message);
    }


    // Maximum 5 messages per 10 seconds

    private void checkRateLimit(Long userId) {

        Deque<Long> timestamps =
                messageHistory.computeIfAbsent(
                        userId,
                        key -> new ArrayDeque<>()
                );

        synchronized (timestamps) {

            long now = System.currentTimeMillis();

            while (!timestamps.isEmpty()
                    && now - timestamps.peekFirst() >= 10000) {

                timestamps.removeFirst();
            }

            if (timestamps.size() >= 5) {

                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Maximum 5 messages per 10 seconds"
                );
            }

            timestamps.addLast(now);
        }
    }


    // Get latest chat messages

    public List<ChatMessage> getMessages(String matchId) {

        List<ChatMessage> messages = new ArrayList<>(
                repository.findTop50ByMatchIdOrderByIdDesc(
                        matchId
                )
        );

        Collections.reverse(messages);

        return messages;
    }
}