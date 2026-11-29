package com.gustavo.aestheticsapi.dto;

import com.gustavo.aestheticsapi.domain.enums.UserRole;

public record WebSessionResponseDTO(Long id, String name, UserRole role, Long establishmentId) {
}
