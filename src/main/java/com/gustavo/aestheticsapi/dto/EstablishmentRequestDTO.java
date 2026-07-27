package com.gustavo.aestheticsapi.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record EstablishmentRequestDTO(
        @NotBlank String name,
        @NotBlank String slug,
        @Email @NotBlank String ownerEmail
) {
}
