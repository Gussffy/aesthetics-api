package com.gustavo.aestheticsapi.service;

import com.gustavo.aestheticsapi.domain.entity.*;
import com.gustavo.aestheticsapi.domain.enums.AppointmentStatus;
import com.gustavo.aestheticsapi.domain.enums.UserRole;
import com.gustavo.aestheticsapi.dto.BookingDtos.AppointmentView;
import com.gustavo.aestheticsapi.dto.BookingDtos.Reservation;
import com.gustavo.aestheticsapi.exception.*;
import com.gustavo.aestheticsapi.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static com.gustavo.aestheticsapi.domain.enums.AppointmentStatus.*;

@Service
@RequiredArgsConstructor
public class WebBookingService {
    private final AppointmentRepository appointments;
    private final BranchRepository branches;
    private final BranchAestheticServiceRepository links;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<LocalDateTime> slots(String slug, Long branchId, Long serviceId, LocalDate day) {
        LocalDateTime now = BookingRules.now();
        BookingRules.validateDate(day, now);
        Branch branch = branches.findById(branchId).orElseThrow(this::noBranch);
        if (!branch.getEstablishment().getSlug().equals(slug)) throw noBranch();
        var service = bookableService(branch, serviceId);
        return availableSlots(branch, day, service.getDurationMinutes(), now, null);
    }

    @Transactional(readOnly = true)
    public List<LocalDateTime> rescheduleSlots(User actor, Long id, LocalDate day) {
        var appointment = scopedAppointment(actor, id);
        ensureReschedulable(appointment);
        LocalDateTime now = BookingRules.now();
        BookingRules.validateDate(day, now);
        bookableService(appointment.getBranch(), appointment.getService().getId());
        return availableSlots(appointment.getBranch(), day, BookingRules.duration(appointment), now, id);
    }

    @Transactional(readOnly = true)
    public List<AppointmentView> list(User actor) {
        List<Appointment> items = actor.getRole() == UserRole.OWNER
                ? appointments.findByEstablishmentId(BookingWorkspaceService.ownerEstablishment(actor).getId())
                : appointments.findByClientId(actor.getId());
        return items.stream().sorted(Comparator.comparing(Appointment::getScheduledAt).reversed())
                .map(BookingRules::view).toList();
    }

    @Transactional
    public AppointmentView reserve(User client, Reservation input) {
        users.lockAccount(client.getId()).orElseThrow(this::noAppointment);
        var previous = appointments.findByClientIdAndRequestKey(client.getId(), input.requestKey());
        if (previous.isPresent()) {
            var item = previous.get();
            if (!item.getBranch().getId().equals(input.branchId()) || !item.getService().getId().equals(input.serviceId())
                    || !item.getScheduledAt().equals(input.scheduledAt())) {
                throw new ConflictException("Esta solicitação já foi usada para outra reserva.");
            }
            return BookingRules.view(item);
        }

        Branch branch = branches.lockBranch(input.branchId()).orElseThrow(this::noBranch);
        var service = bookableService(branch, input.serviceId());
        validateSlot(branch, client.getId(), input.scheduledAt(), service.getDurationMinutes(), null);

        Appointment appointment = new Appointment();
        appointment.setClient(client);
        appointment.setBranch(branch);
        appointment.setEstablishment(branch.getEstablishment());
        appointment.setService(service);
        appointment.setScheduledAt(input.scheduledAt());
        appointment.setBookedDurationMinutes(service.getDurationMinutes());
        appointment.setBookedPrice(service.getPrice());
        appointment.setRequestKey(input.requestKey());
        appointment.setStatus(PENDING);
        return BookingRules.view(appointments.save(appointment));
    }

    @Transactional
    public AppointmentView reschedule(User actor, Long id, LocalDateTime start) {
        requireAppointmentAccess(actor, id);
        var clientId = appointments.findClientId(id).orElseThrow(this::noAppointment);
        users.lockAccount(clientId).orElseThrow(this::noAppointment);
        lockAppointmentBranch(id);
        var appointment = scopedAppointment(actor, id);
        ensureReschedulable(appointment);
        bookableService(appointment.getBranch(), appointment.getService().getId());
        validateSlot(appointment.getBranch(), clientId, start, BookingRules.duration(appointment), id);
        if (!start.equals(appointment.getScheduledAt())) {
            appointment.setScheduledAt(start);
            if (actor.getRole() == UserRole.CLIENT) appointment.setStatus(PENDING);
        }
        return BookingRules.view(appointment);
    }

    @Transactional
    public AppointmentView changeStatus(User actor, Long id, AppointmentStatus next) {
        requireAppointmentAccess(actor, id);
        lockAppointmentBranch(id);
        var item = scopedAppointment(actor, id);
        var current = item.getStatus();
        boolean future = item.getScheduledAt().isAfter(BookingRules.now());
        boolean owner = actor.getRole() == UserRole.OWNER;
        if (!owner && next != CANCELLED) throw new org.springframework.security.access.AccessDeniedException("Ação restrita.");
        if (current == next) return BookingRules.view(item);

        boolean allowed = switch (next) {
            case CONFIRMED -> owner && current == PENDING && future;
            case COMPLETED -> owner && current == CONFIRMED && !future;
            case CANCELLED -> (current == PENDING || current == CONFIRMED) && (owner || future);
            default -> false;
        };
        if (!allowed) throw new ConflictException("Esta alteração não está disponível para o agendamento.");
        item.setStatus(next);
        return BookingRules.view(item);
    }

    private void ensureReschedulable(Appointment item) {
        if ((item.getStatus() != PENDING && item.getStatus() != CONFIRMED)
                || !item.getScheduledAt().isAfter(BookingRules.now())) {
            throw new ConflictException("Este agendamento não pode ser reagendado.");
        }
    }

    private void lockAppointmentBranch(Long id) {
        Long branchId = appointments.findBranchId(id).orElseThrow(this::noAppointment);
        branches.lockBranch(branchId).orElseThrow(this::noAppointment);
    }

    private Appointment scopedAppointment(User actor, Long id) {
        return appointments.findById(id).filter(item -> actor.getRole() == UserRole.OWNER
                        ? item.getEstablishment().getId().equals(BookingWorkspaceService.ownerEstablishment(actor).getId())
                        : item.getClient().getId().equals(actor.getId()))
                .orElseThrow(this::noAppointment);
    }

    private void requireAppointmentAccess(User actor, Long id) {
        boolean accessible = actor.getRole() == UserRole.OWNER
                ? appointments.existsByIdAndEstablishmentId(id, BookingWorkspaceService.ownerEstablishment(actor).getId())
                : appointments.existsByIdAndClientId(id, actor.getId());
        if (!accessible) throw noAppointment();
    }

    private AestheticService bookableService(Branch branch, Long serviceId) {
        if (!Boolean.TRUE.equals(branch.getActive()) || !Boolean.TRUE.equals(branch.getEstablishment().getActive())) {
            throw noBranch();
        }
        return links.findByBranchIdAndServiceId(branch.getId(), serviceId)
                .filter(link -> Boolean.TRUE.equals(link.getAvailable())).map(BranchAestheticService::getService)
                .filter(service -> Boolean.TRUE.equals(service.getActive())
                        && service.getDurationMinutes() != null && service.getDurationMinutes() > 0
                        && service.getDurationMinutes() <= 480
                        && service.getEstablishment().getId().equals(branch.getEstablishment().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Serviço indisponível nesta unidade."));
    }

    private List<LocalDateTime> availableSlots(Branch branch, LocalDate day, int duration, LocalDateTime now, Long ignoredId) {
        if (!BookingRules.openOn(branch, day)) return List.of();
        var existing = branchAppointments(branch, day);
        List<LocalDateTime> result = new ArrayList<>();
        var closing = day.atTime(BookingRules.closes(branch));
        for (var time = day.atTime(BookingRules.opens(branch)); !time.plusMinutes(duration).isAfter(closing);
             time = time.plusMinutes(BookingRules.STEP_MINUTES)) {
            if (time.isAfter(now) && !conflicts(existing, time, duration, ignoredId)) result.add(time);
        }
        return result;
    }

    private void validateSlot(Branch branch, Long clientId, LocalDateTime start, int duration, Long ignoredId) {
        LocalDateTime now = BookingRules.now();
        LocalDate day = start.toLocalDate();
        BookingRules.validateDate(day, now);
        if (!start.isAfter(now) || !BookingRules.withinHours(branch, start, duration)) {
            throw new AppointmentException("Escolha um dos horários disponíveis na unidade.");
        }
        if (conflicts(branchAppointments(branch, day), start, duration, ignoredId)) {
            throw new ConflictException("Este horário acaba de ficar indisponível. Escolha outro.");
        }
        var clientItems = appointments.findByClientIdAndScheduledAtGreaterThanEqualAndScheduledAtLessThan(
                clientId, day.minusDays(1).atStartOfDay(), day.plusDays(1).atStartOfDay());
        if (conflicts(clientItems, start, duration, ignoredId)) {
            throw new ConflictException("O cliente já tem um agendamento que coincide com este horário.");
        }
    }

    private List<Appointment> branchAppointments(Branch branch, LocalDate day) {
        return appointments.findByBranchIdAndScheduledAtGreaterThanEqualAndScheduledAtLessThan(
                branch.getId(), day.minusDays(1).atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    private boolean conflicts(List<Appointment> existing, LocalDateTime start, int duration, Long ignoredId) {
        return existing.stream().filter(item -> item.getStatus() != CANCELLED && !Objects.equals(item.getId(), ignoredId))
                .anyMatch(item -> BookingRules.overlap(start, duration, item.getScheduledAt(), BookingRules.duration(item)));
    }

    private ResourceNotFoundException noBranch() { return new ResourceNotFoundException("Unidade indisponível."); }
    private ResourceNotFoundException noAppointment() { return new ResourceNotFoundException("Agendamento não encontrado."); }
}
