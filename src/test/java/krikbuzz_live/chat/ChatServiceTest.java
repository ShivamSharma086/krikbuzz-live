package krikbuzz_live.chat;

import krikbuzz_live.ai.AiModerationService;
import krikbuzz_live.auth.User;
import krikbuzz_live.auth.UserRepository;
import krikbuzz_live.match.MatchRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatServiceTest {

    private ChatRepository repository;
    private UserRepository userRepository;
    private MatchRepository matchRepository;
    private AiModerationService moderationService;
    private ChatService chatService;

    // Prepare test data
    @BeforeEach
    void setUp() {

        repository = mock(ChatRepository.class);
        userRepository = mock(UserRepository.class);
        matchRepository = mock(MatchRepository.class);
        moderationService = mock(AiModerationService.class);

        chatService = new ChatService(
                repository,
                userRepository,
                matchRepository,
                moderationService
        );

        User user = new User();
        user.setId(1L);
        user.setName("Test User");
        user.setEmail("test@example.com");

        when(matchRepository.existsById("demo"))
                .thenReturn(true);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(repository.save(any(ChatMessage.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }

    // Test valid chat message
    @Test
    void testValidMessage() {

        when(moderationService.isMessageSafe("Great match!"))
                .thenReturn(true);

        ChatRequest request =
                new ChatRequest("Great match!");

        ChatMessage message = chatService.sendMessage(
                "demo",
                "test@example.com",
                request
        );

        assertNotNull(message);
        assertEquals("demo", message.getMatchId());
        assertEquals(1L, message.getUserId());
        assertEquals("Test User", message.getSenderName());
        assertEquals("Great match!", message.getText());

        verify(repository).save(any(ChatMessage.class));
    }

    // Test abusive message rejection
    @Test
    void testAbusiveMessage() {

        when(moderationService.isMessageSafe(anyString()))
                .thenReturn(false);

        ChatRequest request =
                new ChatRequest("You are an idiot");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatService.sendMessage(
                        "demo",
                        "test@example.com",
                        request
                )
        );

        assertEquals(422, exception.getStatusCode().value());

        verify(repository, never())
                .save(any(ChatMessage.class));
    }

    // Test maximum five messages per ten seconds
    @Test
    void testRateLimit() {

        when(moderationService.isMessageSafe(anyString()))
                .thenReturn(true);

        for (int i = 1; i <= 5; i++) {

            chatService.sendMessage(
                    "demo",
                    "test@example.com",
                    new ChatRequest("Message " + i)
            );
        }

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatService.sendMessage(
                        "demo",
                        "test@example.com",
                        new ChatRequest("Message 6")
                )
        );

        assertEquals(429, exception.getStatusCode().value());

        verify(repository, times(5))
                .save(any(ChatMessage.class));

        verify(moderationService, times(5))
                .isMessageSafe(anyString());
    }

    // Test Gemini unavailable
    @Test
    void testModerationUnavailable() {

        when(moderationService.isMessageSafe(anyString()))
                .thenThrow(
                        new IllegalStateException("Quota exhausted")
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatService.sendMessage(
                        "demo",
                        "test@example.com",
                        new ChatRequest("Hello")
                )
        );

        assertEquals(503, exception.getStatusCode().value());

        verify(repository, never())
                .save(any(ChatMessage.class));
    }

    // Test invalid match
    @Test
    void testMatchNotFound() {

        when(matchRepository.existsById("invalid"))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatService.sendMessage(
                        "invalid",
                        "test@example.com",
                        new ChatRequest("Hello")
                )
        );

        assertEquals(404, exception.getStatusCode().value());

        verifyNoInteractions(moderationService);
        verifyNoInteractions(repository);
    }

    // Test invalid user
    @Test
    void testUserNotFound() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatService.sendMessage(
                        "demo",
                        "unknown@example.com",
                        new ChatRequest("Hello")
                )
        );

        assertEquals(401, exception.getStatusCode().value());

        verifyNoInteractions(moderationService);
        verifyNoInteractions(repository);
    }

    // Test chat history order
    @Test
    void testChatHistory() {

        ChatMessage firstMessage = new ChatMessage();
        firstMessage.setId(1L);
        firstMessage.setText("First message");

        ChatMessage secondMessage = new ChatMessage();
        secondMessage.setId(2L);
        secondMessage.setText("Second message");

        ChatMessage thirdMessage = new ChatMessage();
        thirdMessage.setId(3L);
        thirdMessage.setText("Third message");

        when(repository.findTop50ByMatchIdOrderByIdDesc("demo"))
                .thenReturn(List.of(
                        thirdMessage,
                        secondMessage,
                        firstMessage
                ));

        List<ChatMessage> messages =
                chatService.getMessages("demo");

        assertEquals(3, messages.size());

        assertEquals("First message", messages.get(0).getText());
        assertEquals("Second message", messages.get(1).getText());
        assertEquals("Third message", messages.get(2).getText());
    }
}