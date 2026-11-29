package com.gustavo.aestheticsapi.dto;

import com.gustavo.aestheticsapi.domain.enums.AppointmentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AgendaAppointmentResponseDTO(
        Long id,
        String clientName,
        String serviceName,
        LocalDateTime scheduledAt,
        AppointmentStatus status,
        BigDecimal servicePrice
) {
}
