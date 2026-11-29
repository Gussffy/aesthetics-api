package com.gustavo.aestheticsapi.domain.entity;

import com.gustavo.aestheticsapi.domain.enums.AppointmentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "appointments", uniqueConstraints = @UniqueConstraint(
        name = "uk_appointment_client_request", columnNames = {"client_id", "request_key"}))
@Getter
@Setter
@NoArgsConstructor
public class Appointment {

    @Id
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn (name = "client_id")
    private User client;

    @ManyToOne
    @JoinColumn (name = "service_id")
    private AestheticService service;

    @ManyToOne
    @JoinColumn (name = "establishment_id", nullable = false)
    private Establishment establishment;

    @ManyToOne
    @JoinColumn (name = "branch_id", nullable = false)
    private Branch branch;

    @Column (nullable = false)
    private LocalDateTime scheduledAt;

    private Integer bookedDurationMinutes;

    private BigDecimal bookedPrice;

    @Column(name = "request_key")
    private UUID requestKey;

    @Enumerated (EnumType.STRING)
    private AppointmentStatus status;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
