package com.gustavo.aestheticsapi.dto;

import com.gustavo.aestheticsapi.domain.enums.AppointmentStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class BookingDtos {
    private BookingDtos() {}

    public record EstablishmentInput(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 80) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") String slug,
            @NotBlank @Size(max = 120) String ownerName,
            @NotBlank @Email @Size(max = 190) String ownerEmail) {}

    public record EstablishmentView(Long id, String name, String slug, String ownerName,
                                    String ownerEmail, boolean active, boolean invited) {}

    public record Invitation(EstablishmentView establishment, String token) {}
    public record Activation(@NotBlank @Pattern(regexp = "[a-f0-9]{64}") String token,
                             @NotBlank @Size(min = 8, max = 72) String password) {}
    public record ActiveInput(@NotNull Boolean active) {}
    public record Registration(@NotBlank @Size(max = 120) String name,
                               @NotBlank @Email @Size(max = 190) String email,
                               @NotBlank @Size(min = 8, max = 72) String password) {}
    public record BranchInput(@NotBlank @Size(max = 120) String name,
                              @NotBlank @Size(max = 240) String address,
                              @NotNull @Min(0) @Max(127) Integer workingDays,
                              @NotNull java.time.LocalTime opensAt,
                              @NotNull java.time.LocalTime closesAt,
                              @NotNull Boolean active) {}
    public record BranchView(Long id, String name, String address, int workingDays,
                             java.time.LocalTime opensAt, java.time.LocalTime closesAt,
                             boolean active, List<Long> serviceIds) {}
    public record ServiceInput(@NotBlank @Size(max = 120) String name,
                               @Size(max = 1000) String description,
                               @NotBlank @Size(max = 80) String category,
                               @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
                               @NotNull @Min(15) @Max(480) Integer durationMinutes,
                               @NotNull Boolean active) {}
    public record ServiceView(Long id, String name, String description, String category,
                              BigDecimal price, int durationMinutes, boolean active) {}
    public record OwnerSetup(List<BranchView> branches, List<ServiceView> services) {}
    public record PublicStudio(Long id, String name, String slug) {}
    public record Catalog(PublicStudio studio, List<BranchView> branches, List<ServiceView> services) {}
    public record Reservation(@NotNull @Positive Long branchId, @NotNull @Positive Long serviceId,
                              @NotNull LocalDateTime scheduledAt, @NotNull UUID requestKey) {}
    public record Reschedule(@NotNull LocalDateTime scheduledAt) {}
    public record StatusInput(@NotNull AppointmentStatus status) {}
    public record AppointmentView(Long id, String clientName, String serviceName, LocalDateTime scheduledAt,
                                  AppointmentStatus status, BigDecimal servicePrice, int durationMinutes,
                                  Long branchId, String branchName, Long serviceId, String establishmentName,
                                  String establishmentSlug) {}
}
