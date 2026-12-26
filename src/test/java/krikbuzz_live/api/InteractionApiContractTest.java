package krikbuzz_live.api;

import krikbuzz_live.prediction.*;
import krikbuzz_live.chat.*;
import krikbuzz_live.ai.*;
import krikbuzz_live.ball.*;
import krikbuzz_live.websocket.LiveWebSocketHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class InteractionApiContractTest {

    private MockMvc mockMvc;

    private PredictionService predictionService;
    private ChatService chatService;
    private AskMatchService askMatchService;
    private BallSimulator ballSimulator;
    private LiveWebSocketHandler webSocketHandler;

    private Authentication authentication;

    // Prepare test environment
    @BeforeEach
    void setUp() {

        predictionService = mock(PredictionService.class);
        chatService = mock(ChatService.class);
        askMatchService = mock(AskMatchService.class);
        ballSimulator = mock(BallSimulator.class);
        webSocketHandler = mock(LiveWebSocketHandler.class);

        authentication =
                new UsernamePasswordAuthenticationToken(
                        "test@example.com",
                        null,
                        List.of()
                );

        mockMvc = MockMvcBuilders.standaloneSetup(
                new PredictionController(predictionService),
                new ChatController(chatService, webSocketHandler),
                new AskMatchController(askMatchService),
                new SimulationController(ballSimulator)
        ).build();
    }

    // Test successful prediction
    @Test
    void testPredictionSuccess() throws Exception {

        Prediction prediction = new Prediction();

        prediction.setId(1L);
        prediction.setMatchId("demo");
        prediction.setUserId(1L);
        prediction.setInnings(1);
        prediction.setOverNumber(2);
        prediction.setBucket("6-10");

        when(predictionService.submitPrediction(
                eq("demo"),
                eq("test@example.com"),
                any(PredictionRequest.class)
        )).thenReturn(prediction);

        mockMvc.perform(post("/api/matches/demo/predictions")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "innings": 1,
                                    "over": 2,
                                    "bucket": "6-10"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchId").value("demo"))
                .andExpect(jsonPath("$.innings").value(1))
                .andExpect(jsonPath("$.overNumber").value(2))
                .andExpect(jsonPath("$.bucket").value("6-10"));
    }

    // Test duplicate prediction
    @Test
    void testDuplicatePrediction() throws Exception {

        when(predictionService.submitPrediction(
                anyString(),
                anyString(),
                any(PredictionRequest.class)
        )).thenThrow(new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Prediction already submitted"
        ));

        mockMvc.perform(post("/api/matches/demo/predictions")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "innings": 1,
                                    "over": 2,
                                    "bucket": "6-10"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    // Test locked prediction
    @Test
    void testLatePrediction() throws Exception {

        when(predictionService.submitPrediction(
                anyString(),
                anyString(),
                any(PredictionRequest.class)
        )).thenThrow(new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Prediction is locked or over is unavailable"
        ));

        mockMvc.perform(post("/api/matches/demo/predictions")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "innings": 1,
                                    "over": 2,
                                    "bucket": "0-5"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    // Test invalid prediction bucket
    @Test
    void testInvalidBucket() throws Exception {

        mockMvc.perform(post("/api/matches/demo/predictions")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "innings": 1,
                                    "over": 2,
                                    "bucket": "INVALID"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(predictionService);
    }

    // Test successful chat message
    @Test
    void testChatSuccess() throws Exception {

        ChatMessage message = new ChatMessage();

        message.setId(1L);
        message.setMatchId("demo");
        message.setUserId(1L);
        message.setSenderName("Test User");
        message.setText("Great match!");

        when(chatService.sendMessage(
                eq("demo"),
                eq("test@example.com"),
                any(ChatRequest.class)
        )).thenReturn(message);

        mockMvc.perform(post("/api/matches/demo/chat")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "text": "Great match!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Great match!"))
                .andExpect(jsonPath("$.senderName").value("Test User"));

        verify(webSocketHandler).broadcast(
                contains("\"type\":\"chat\"")
        );
    }

    // Test abusive message
    @Test
    void testAbusiveChat() throws Exception {

        when(chatService.sendMessage(
                anyString(),
                anyString(),
                any(ChatRequest.class)
        )).thenThrow(new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Message contains inappropriate content"
        ));

        mockMvc.perform(post("/api/matches/demo/chat")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "text": "You are an idiot"
                                }
                                """))
                .andExpect(status().is(422));

        verifyNoInteractions(webSocketHandler);
    }

    // Test chat rate limit
    @Test
    void testChatRateLimit() throws Exception {

        when(chatService.sendMessage(
                anyString(),
                anyString(),
                any(ChatRequest.class)
        )).thenThrow(new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Maximum 5 messages per 10 seconds"
        ));

        mockMvc.perform(post("/api/matches/demo/chat")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "text": "Hello"
                                }
                                """))
                .andExpect(status().isTooManyRequests());

        verifyNoInteractions(webSocketHandler);
    }

    // Test chat moderation unavailable
    @Test
    void testChatUnavailable() throws Exception {

        when(chatService.sendMessage(
                anyString(),
                anyString(),
                any(ChatRequest.class)
        )).thenThrow(new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Chat moderation temporarily unavailable"
        ));

        mockMvc.perform(post("/api/matches/demo/chat")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "text": "Hello"
                                }
                                """))
                .andExpect(status().isServiceUnavailable());

        verifyNoInteractions(webSocketHandler);
    }

    // Test empty chat message
    @Test
    void testEmptyChat() throws Exception {

        mockMvc.perform(post("/api/matches/demo/chat")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "text": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    // Test chat history
    @Test
    void testChatHistory() throws Exception {

        ChatMessage message = new ChatMessage();

        message.setId(1L);
        message.setText("Great match!");
        message.setSenderName("Test User");

        when(chatService.getMessages("demo"))
                .thenReturn(List.of(message));

        mockMvc.perform(get("/api/matches/demo/chat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].text").value("Great match!"));
    }

    // Test Ask the Match
    @Test
    void testAskMatchSuccess() throws Exception {

        when(askMatchService.askMatch(
                "demo",
                "What is the score?"
        )).thenReturn(
                "The current score is 120/3 after 15.0 overs."
        );

        mockMvc.perform(post("/api/matches/demo/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "question": "What is the score?"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(
                        "The current score is 120/3 after 15.0 overs."
                ));
    }

    // Test unsupported AI question
    @Test
    void testUnsupportedQuestion() throws Exception {

        when(askMatchService.askMatch(
                anyString(),
                anyString()
        )).thenReturn(
                "I cannot answer this question."
        );

        mockMvc.perform(post("/api/matches/demo/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "question": "Who will win?"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(
                        "I cannot answer this question."
                ));
    }

    // Test empty AI question
    @Test
    void testEmptyQuestion() throws Exception {

        mockMvc.perform(post("/api/matches/demo/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "question": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(askMatchService);
    }

    // Test Gemini unavailable
    @Test
    void testAskMatchUnavailable() throws Exception {

        when(askMatchService.askMatch(
                anyString(),
                anyString()
        )).thenThrow(new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "AI service unavailable"
        ));

        mockMvc.perform(post("/api/matches/demo/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "question": "What is the score?"
                                }
                                """))
                .andExpect(status().isServiceUnavailable());
    }

    // Test unsupported content type
    @Test
    void testAskInvalidContentType() throws Exception {

        mockMvc.perform(post("/api/matches/demo/ask")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("What is the score?"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(askMatchService);
    }

    // Test simulation response
    @Test
    void testSimulationSuccess() throws Exception {

        Ball ball = new Ball();

        ball.setMatchId("demo");
        ball.setSeq(101L);
        ball.setTotalRuns(4);
        ball.setLegalDelivery(true);

        when(ballSimulator.simulateMatchBall("demo"))
                .thenReturn(ball);

        mockMvc.perform(post("/api/matches/demo/simulate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.ball.matchId").value("demo"))
                .andExpect(jsonPath("$.ball.seq").value(101))
                .andExpect(jsonPath("$.ball.totalRuns").value(4));
    }

    // Test invalid simulation match
    @Test
    void testSimulationMatchNotFound() throws Exception {

        when(ballSimulator.simulateMatchBall("invalid"))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Match not found"
                ));

        mockMvc.perform(post("/api/matches/invalid/simulate"))
                .andExpect(status().isNotFound());
    }
}