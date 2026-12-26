package krikbuzz_live.prediction;

import jakarta.validation.constraints.*;

public record PredictionRequest(

        @Min(1)
        int innings,

        @Min(0)
        int over,

        @NotBlank
        @Pattern(regexp = "0-5|6-10|11\\+")
        String bucket

) {}