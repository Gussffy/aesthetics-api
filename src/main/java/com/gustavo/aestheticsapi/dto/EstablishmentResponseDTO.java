package com.gustavo.aestheticsapi.dto;

public record EstablishmentResponseDTO(
        Long id,
        String name,
        String slug,
        String ownerEmail,
        Boolean active
) {
}
