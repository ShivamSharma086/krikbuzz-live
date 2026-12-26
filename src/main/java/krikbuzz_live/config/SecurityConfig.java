package krikbuzz_live.config;

import jakarta.servlet.DispatcherType;
import krikbuzz_live.auth.JwtAuthenticationFilter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(
                                (request, response, error) ->
                                        response.sendError(401)
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // Public pages and authentication APIs

                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/login.html",
                                "/signup.html",
                                "/test.html",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/favicon.ico",
                                "/api/health",
                                "/api/auth/signup",
                                "/api/auth/login",
                                "/ws"
                        ).permitAll()

                        // Public match APIs

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/matches",
                                "/api/matches/**"
                        ).permitAll()

                        // Admin-only APIs

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/matches",
                                "/api/matches/*/simulate"
                        ).hasRole("ADMIN")

                        // Prediction, chat and Ask the Match

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/matches/*/predictions",
                                "/api/matches/*/chat",
                                "/api/matches/*/ask"
                        ).hasAnyRole("FAN", "ADMIN")

                        // User profile

                        .requestMatchers(
                                "/api/auth/me"
                        ).authenticated()

                        // Gemini AI test API (NEW)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/ai/test"
                        ).hasAnyRole("FAN", "ADMIN")

                        // Block unauthorized endpoints

                        .anyRequest().denyAll()
                )

                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}