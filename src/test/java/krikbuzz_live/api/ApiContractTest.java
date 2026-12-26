package krikbuzz_live.api;

import krikbuzz_live.auth.AuthController;
import krikbuzz_live.auth.AuthService;
import krikbuzz_live.auth.SignupRequest;
import krikbuzz_live.auth.LoginRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiContractTest {

    private MockMvc mockMvc;
    private AuthService authService;

    // Prepare test environment
    @BeforeEach
    void setUp() {

        authService = mock(AuthService.class);

        AuthController authController =
                new AuthController(authService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(authController)
                .build();
    }

    // Test successful signup
    @Test
    void testSignupSuccess() throws Exception {

        when(authService.signup(any(SignupRequest.class)))
                .thenReturn(Map.of(
                        "token", "test-jwt-token",
                        "user", Map.of(
                                "id", 1,
                                "name", "Test User",
                                "email", "test@example.com",
                                "role", "FAN"
                        )
                ));

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test User",
                                    "email": "test@example.com",
                                    "password": "Test@12345"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.user.name")
                        .value("Test User"))
                .andExpect(jsonPath("$.user.email")
                        .value("test@example.com"))
                .andExpect(jsonPath("$.user.role")
                        .value("FAN"));
    }

    // Test successful login
    @Test
    void testLoginSuccess() throws Exception {

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(Map.of(
                        "token", "test-jwt-token",
                        "user", Map.of(
                                "id", 1,
                                "email", "test@example.com",
                                "role", "FAN"
                        )
                ));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "test@example.com",
                                    "password": "Test@12345"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.user.email")
                        .value("test@example.com"));
    }

    // Test invalid email
    @Test
    void testInvalidEmail() throws Exception {

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test User",
                                    "email": "invalid-email",
                                    "password": "Test@12345"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    // Test short password
    @Test
    void testInvalidPassword() throws Exception {

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test User",
                                    "email": "test@example.com",
                                    "password": "123"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    // Test duplicate email
    @Test
    void testDuplicateEmail() throws Exception {

        when(authService.signup(any(SignupRequest.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Email already exists"
                ));

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test User",
                                    "email": "test@example.com",
                                    "password": "Test@12345"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    // Test incorrect login credentials
    @Test
    void testInvalidLogin() throws Exception {

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid credentials"
                ));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "test@example.com",
                                    "password": "wrongpassword"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    // Test missing request fields
    @Test
    void testMissingFields() throws Exception {

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    // Test unsupported content type
    @Test
    void testUnsupportedContentType() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Invalid request"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(authService);
    }
}