package krikbuzz_live.auth;

import jakarta.validation.constraints.*;

public record SignupRequest(

        @NotBlank
        @Size(max = 100)
        String name,

        @NotBlank
        @Email
        @Size(max = 150)
        String email,

        @NotBlank
        @Size(min = 8, max = 64)
        String password

) {}