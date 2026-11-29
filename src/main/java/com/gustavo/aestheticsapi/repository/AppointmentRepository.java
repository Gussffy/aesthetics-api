package com.gustavo.aestheticsapi.repository;

import com.gustavo.aestheticsapi.domain.entity.Appointment;
import com.gustavo.aestheticsapi.domain.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    // Metodo para encontrar todos os agendamentos de um cliente específico
    List<Appointment> findByClientId(Long userId);

    Optional<Appointment> findByClientIdAndRequestKey(Long clientId, UUID requestKey);

    @Query("select a.branch.id from Appointment a where a.id = :id")
    Optional<Long> findBranchId(Long id);

    @Query("select a.client.id from Appointment a where a.id = :id")
    Optional<Long> findClientId(Long id);

    List<Appointment> findByBranchIdAndScheduledAtGreaterThanEqualAndScheduledAtLessThan(
            Long branchId, LocalDateTime from, LocalDateTime to);

    List<Appointment> findByClientIdAndScheduledAtGreaterThanEqualAndScheduledAtLessThan(
            Long clientId, LocalDateTime from, LocalDateTime to);

    List<Appointment> findByScheduledAtBetween(LocalDateTime start, LocalDateTime end);

    List<Appointment> findByEstablishmentId(Long establishmentId);

    boolean existsByIdAndEstablishmentId(Long id, Long establishmentId);

    boolean existsByIdAndClientId(Long id, Long clientId);

    List<Appointment> findByBranchId(Long branchId);

    List<Appointment> findByClientIdAndEstablishmentId(Long clientId, Long establishmentId);

    List<Appointment> findByBranchIdAndScheduledAtBetween(Long branchId, LocalDateTime start, LocalDateTime end);

    @Query("SELECT COALESCE(SUM(s.price), 0) " +
            "FROM Appointment a " +
            "JOIN a.service s " +
            "WHERE a.branch.id = :branchId " +
            "AND a.scheduledAt BETWEEN :start AND :end " +
            "AND a.status IN :statuses")
    BigDecimal sumProjectedRevenueByBranchByPeriod(@Param("branchId") Long branchId,
                                                   @Param("start") LocalDateTime start,
                                                   @Param("end") LocalDateTime end,
                                                   @Param("statuses") List<AppointmentStatus> statuses);
    
    @Query("SELECT COALESCE(SUM(s.price), 0) " +
            "FROM Appointment a " +
            "JOIN a.service s " +
            "WHERE a.scheduledAt BETWEEN :start AND :end " +
            "AND a.status IN :statuses")
    BigDecimal sumProjectedRevenue(@Param("start") LocalDateTime start,
                                   @Param("end") LocalDateTime end,
                                   @Param("statuses") List<AppointmentStatus> statuses);

    @Query("SELECT COALESCE(SUM(s.price), 0) " +
            "FROM Appointment a " +
            "JOIN a.service s " +
            "WHERE a.scheduledAt >= :start AND a.scheduledAt <= :end " +
            "AND a.status IN :statuses")
    BigDecimal sumProjectedRevenueByPeriod(@Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end,
                                           @Param("statuses") List<AppointmentStatus> statuses);
}
