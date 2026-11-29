package com.gustavo.aestheticsapi;

import com.gustavo.aestheticsapi.service.BookingRules;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class BookingRulesTest {
    @Test
    void overlapping_services_conflict_but_adjacent_services_fit() {
        LocalDateTime start = LocalDateTime.of(2030, 5, 6, 9, 0);
        assertThat(BookingRules.overlap(start, 45, start.plusMinutes(30), 30)).isTrue();
        assertThat(BookingRules.overlap(start, 45, start.plusMinutes(45), 30)).isFalse();
    }
}
