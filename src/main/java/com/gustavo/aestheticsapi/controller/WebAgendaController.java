package com.gustavo.aestheticsapi.controller;

import com.gustavo.aestheticsapi.dto.BookingDtos.*;
import com.gustavo.aestheticsapi.service.WebAccountsService;
import com.gustavo.aestheticsapi.service.WebBookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.gustavo.aestheticsapi.domain.enums.UserRole.*;

@RestController
@RequestMapping("/web/appointments")
@RequiredArgsConstructor
public class WebAgendaController {

    private final WebAccountsService accounts;
    private final WebBookingService appointments;

    @GetMapping("/agenda")
    @PreAuthorize("hasRole('OWNER')")
    public List<AppointmentView> findAgenda(Authentication auth) {
        return appointments.list(accounts.actor(auth, OWNER));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<AppointmentView> mine(Authentication auth) {
        return appointments.list(accounts.actor(auth, CLIENT));
    }

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentView reserve(Authentication auth, @RequestBody @Valid Reservation input) {
        return appointments.reserve(accounts.actor(auth, CLIENT), input);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER', 'CLIENT')")
    public AppointmentView status(Authentication auth, @PathVariable Long id, @RequestBody @Valid StatusInput input) {
        return appointments.changeStatus(accounts.actor(auth, OWNER, CLIENT), id, input.status());
    }

    @GetMapping("/{id}/slots")
    @PreAuthorize("hasAnyRole('OWNER', 'CLIENT')")
    public List<LocalDateTime> rescheduleSlots(Authentication auth, @PathVariable Long id, @RequestParam LocalDate day) {
        return appointments.rescheduleSlots(accounts.actor(auth, OWNER, CLIENT), id, day);
    }

    @PatchMapping("/{id}/reschedule")
    @PreAuthorize("hasAnyRole('OWNER', 'CLIENT')")
    public AppointmentView reschedule(Authentication auth, @PathVariable Long id, @RequestBody @Valid Reschedule input) {
        return appointments.reschedule(accounts.actor(auth, OWNER, CLIENT), id, input.scheduledAt());
    }
}
