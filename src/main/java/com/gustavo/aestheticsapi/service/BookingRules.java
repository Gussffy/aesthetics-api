package com.gustavo.aestheticsapi.service;

import com.gustavo.aestheticsapi.domain.entity.Appointment;
import com.gustavo.aestheticsapi.domain.entity.Branch;
import com.gustavo.aestheticsapi.dto.BookingDtos.AppointmentView;
import com.gustavo.aestheticsapi.exception.AppointmentException;

import java.time.*;

public final class BookingRules {
    static final ZoneId ZONE = ZoneId.of("America/Bahia");
    static final int STEP_MINUTES = 30;
    static final int WINDOW_DAYS = 90;

    private BookingRules() {}

    static LocalDateTime now() { return LocalDateTime.now(ZONE); }
    static LocalTime opens(Branch branch) { return branch.getOpensAt() == null ? LocalTime.of(9, 0) : branch.getOpensAt(); }
    static LocalTime closes(Branch branch) { return branch.getClosesAt() == null ? LocalTime.of(18, 0) : branch.getClosesAt(); }
    static int days(Branch branch) { return branch.getWorkingDays() == null ? 63 : branch.getWorkingDays(); }

    static int duration(Appointment item) {
        if (item.getBookedDurationMinutes() != null) return item.getBookedDurationMinutes();
        Integer duration = item.getService().getDurationMinutes();
        return duration == null || duration < 1 ? 30 : duration;
    }

    static void validateDate(LocalDate day, LocalDateTime now) {
        if (day.isBefore(now.toLocalDate()) || day.isAfter(now.toLocalDate().plusDays(WINDOW_DAYS))) {
            throw new AppointmentException("Escolha uma data entre hoje e os próximos 90 dias.");
        }
    }

    static boolean openOn(Branch branch, LocalDate day) {
        return (days(branch) & (1 << (day.getDayOfWeek().getValue() - 1))) != 0;
    }

    static boolean withinHours(Branch branch, LocalDateTime start, int duration) {
        var day = start.toLocalDate();
        var open = day.atTime(opens(branch));
        return openOn(branch, day)
                && !start.isBefore(open)
                && !start.plusMinutes(duration).isAfter(day.atTime(closes(branch)))
                && start.getSecond() == 0 && start.getNano() == 0
                && Duration.between(open, start).toMinutes() % STEP_MINUTES == 0;
    }

    public static boolean overlap(LocalDateTime start, int minutes, LocalDateTime other, int otherMinutes) {
        return start.isBefore(other.plusMinutes(otherMinutes)) && other.isBefore(start.plusMinutes(minutes));
    }

    static AppointmentView view(Appointment item) {
        return new AppointmentView(item.getId(), item.getClient().getName(), item.getService().getName(),
                item.getScheduledAt(), item.getStatus(),
                item.getBookedPrice() != null ? item.getBookedPrice() : item.getService().getPrice(), duration(item),
                item.getBranch().getId(), item.getBranch().getName(), item.getService().getId(),
                item.getEstablishment().getName(), item.getEstablishment().getSlug());
    }
}
