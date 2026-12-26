package krikbuzz_live.api;

import krikbuzz_live.auth.JwtAuthenticationFilter;
import krikbuzz_live.auth.JwtService;
import krikbuzz_live.auth.User;
import krikbuzz_live.auth.Role;
import krikbuzz_live.auth.UserRepository;
import krikbuzz_live.config.SecurityConfig;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.context.WebApplicationContext;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;
import java.util.Optional;
import java.util.Base64;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(
        classes = SecurityContractTest.TestConfig.class
)
class SecurityContractTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;

    private String fanToken;
    private String adminToken;

    // Configure isolated security environment
    @Configuration
    @EnableWebMvc
    @Import({
            SecurityConfig.class,
            JwtAuthenticationFilter.class
    })
    static class TestConfig {

        @Bean
        UserRepository userRepository() {
            return mock(UserRepository.class);
        }

        @Bean
        JwtService jwtService() {

            byte[] key = new byte[32];

            new java.security.SecureRandom().nextBytes(key);

            String secret = Base64.getEncoder()
                    .encodeToString(key);

            return new JwtService(secret);
        }

        @Bean
        TestController testController() {
            return new TestController();
        }
    }

    // Test endpoints for actual security rules
    @RestController
    static class TestController {

        @GetMapping({
                "/api/health",
                "/api/matches",
                "/api/matches/demo",
                "/api/matches/demo/balls",
                "/api/matches/demo/leaderboard",
                "/api/matches/demo/chat",
                "/api/auth/me"
        })
        public Map<String, String> getResponse() {

            return Map.of("status", "ok");
        }

        @PostMapping({
                "/api/matches",
                "/api/matches/demo/predictions",
                "/api/matches/demo/chat",
                "/api/matches/demo/ask",
                "/api/matches/demo/simulate"
        })
        public Map<String, String> postResponse() {

            return Map.of("status", "success");
        }
    }

    // Prepare real JWT tokens
    @BeforeEach
    void setUp() {

        reset(userRepository);

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        User fan = new User();

        fan.setId(1L);
        fan.setName("Test Fan");
        fan.setEmail("fan@example.com");
        fan.setRole(Role.FAN);

        User admin = new User();

        admin.setId(2L);
        admin.setName("Test Admin");
        admin.setEmail("admin@example.com");
        admin.setRole(Role.ADMIN);

        when(userRepository.findByEmail("fan@example.com"))
                .thenReturn(Optional.of(fan));

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(admin));

        fanToken = jwtService.generateToken(fan);
        adminToken = jwtService.generateToken(admin);
    }

    // Test public health endpoint
    @Test
    void testPublicHealth() throws Exception {

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }

    // Test public match list
    @Test
    void testPublicMatches() throws Exception {

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk());
    }

    // Test public ball history
    @Test
    void testPublicBallHistory() throws Exception {

        mockMvc.perform(get("/api/matches/demo/balls"))
                .andExpect(status().isOk());
    }

    // Test public leaderboard
    @Test
    void testPublicLeaderboard() throws Exception {

        mockMvc.perform(get("/api/matches/demo/leaderboard"))
                .andExpect(status().isOk());
    }

    // Test prediction without token
    @Test
    void testPredictionWithoutToken() throws Exception {

        mockMvc.perform(post("/api/matches/demo/predictions"))
                .andExpect(status().isUnauthorized());
    }

    // Test chat without token
    @Test
    void testChatWithoutToken() throws Exception {

        mockMvc.perform(post("/api/matches/demo/chat"))
                .andExpect(status().isUnauthorized());
    }

    // Test Ask the Match without token
    @Test
    void testAskWithoutToken() throws Exception {

        mockMvc.perform(post("/api/matches/demo/ask"))
                .andExpect(status().isUnauthorized());
    }

    // Test profile without token
    @Test
    void testProfileWithoutToken() throws Exception {

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    // Test invalid JWT token
    @Test
    void testInvalidToken() throws Exception {

        mockMvc.perform(get("/api/auth/me")
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        ))
                .andExpect(status().isUnauthorized());
    }

    // Test valid FAN token
    @Test
    void testValidFanToken() throws Exception {

        mockMvc.perform(get("/api/auth/me")
                        .header(
                                "Authorization",
                                "Bearer " + fanToken
                        ))
                .andExpect(status().isOk());
    }

    // Test FAN prediction access
    @Test
    void testFanPrediction() throws Exception {

        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header(
                                "Authorization",
                                "Bearer " + fanToken
                        ))
                .andExpect(status().isOk());
    }

    // Test FAN chat access
    @Test
    void testFanChat() throws Exception {

        mockMvc.perform(post("/api/matches/demo/chat")
                        .header(
                                "Authorization",
                                "Bearer " + fanToken
                        ))
                .andExpect(status().isOk());
    }

    // Test FAN Ask the Match access
    @Test
    void testFanAskMatch() throws Exception {

        mockMvc.perform(post("/api/matches/demo/ask")
                        .header(
                                "Authorization",
                                "Bearer " + fanToken
                        ))
                .andExpect(status().isOk());
    }

    // Test FAN cannot simulate
    @Test
    void testFanSimulationForbidden() throws Exception {

        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header(
                                "Authorization",
                                "Bearer " + fanToken
                        ))
                .andExpect(status().isForbidden());
    }

    // Test FAN cannot create match
    @Test
    void testFanCreateMatchForbidden() throws Exception {

        mockMvc.perform(post("/api/matches")
                        .header(
                                "Authorization",
                                "Bearer " + fanToken
                        ))
                .andExpect(status().isForbidden());
    }

    // Test ADMIN simulation access
    @Test
    void testAdminSimulation() throws Exception {

        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        ))
                .andExpect(status().isOk());
    }

    // Test ADMIN create match access
    @Test
    void testAdminCreateMatch() throws Exception {

        mockMvc.perform(post("/api/matches")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        ))
                .andExpect(status().isOk());
    }

    // Test deleted or unknown user
    @Test
    void testUnknownUserToken() throws Exception {

        User unknown = new User();

        unknown.setEmail("unknown@example.com");
        unknown.setRole(Role.FAN);

        String token = jwtService.generateToken(unknown);

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/auth/me")
                        .header(
                                "Authorization",
                                "Bearer " + token
                        ))
                .andExpect(status().isUnauthorized());
    }

    // Test simulation without authentication
    @Test
    void testSimulationWithoutToken() throws Exception {

        mockMvc.perform(post("/api/matches/demo/simulate"))
                .andExpect(status().isUnauthorized());
    }

    // Test unauthorized endpoint
    @Test
    void testUnknownEndpoint() throws Exception {

        mockMvc.perform(get("/api/private")
                        .header(
                                "Authorization",
                                "Bearer " + fanToken
                        ))
                .andExpect(status().isForbidden());
    }
}