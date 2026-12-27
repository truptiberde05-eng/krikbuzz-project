package com.krikbuzz.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.*;

/** JSON bodies accepted by the API. */
public final class Requests {
    private Requests() { }

    public record Signup(
            @JsonAlias("username") @NotBlank
            @Pattern(regexp = "[\\p{L}\\p{M}\\p{N} ._'-]{2,60}", message = "2-60 letters, digits, spaces or . _ ' -")
            String name,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(min = 8, max = 72, message = "8-72 characters") String password) { }

    public record Login(@NotBlank String email, @NotBlank String password) { }

    public record PredictionRequest(
            @NotNull @Min(1) @Max(2) Integer innings,
            @NotNull @Min(1) Integer over,
            @NotNull @Pattern(regexp = "0-5|6-10|11\\+", message = "Use 0-5, 6-10 or 11+") String bucket) { }

    public record Chat(@NotBlank @Size(max = 280) String message) { }

    public record Ask(@NotBlank @Size(max = 300) String question) { }

    public record Simulate(
            @Pattern(regexp = "START|STOP|STEP|RESET") String action,
            @Min(500) @Max(2900) Integer intervalMs) { }
}
