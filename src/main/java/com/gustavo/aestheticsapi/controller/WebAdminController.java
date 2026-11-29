package com.gustavo.aestheticsapi.controller;

import com.gustavo.aestheticsapi.dto.BookingDtos.*;
import com.gustavo.aestheticsapi.service.WebAccountsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.gustavo.aestheticsapi.domain.enums.UserRole.SUPER_ADMIN;

@RestController
@RequestMapping("/web/admin/establishments")
@PreAuthorize("hasRole('SUPER_ADMIN')")
@RequiredArgsConstructor
public class WebAdminController {
    private final WebAccountsService accounts;

    @GetMapping
    public List<EstablishmentView> list(Authentication authentication) {
        accounts.actor(authentication, SUPER_ADMIN);
        return accounts.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Invitation create(Authentication authentication, @RequestBody @Valid EstablishmentInput input) {
        accounts.actor(authentication, SUPER_ADMIN);
        return accounts.create(input);
    }

    @PostMapping("/{id}/invitation")
    public Invitation renew(Authentication authentication, @PathVariable Long id) {
        accounts.actor(authentication, SUPER_ADMIN);
        return accounts.reinvite(id);
    }

    @PatchMapping("/{id}/active")
    public EstablishmentView active(Authentication authentication, @PathVariable Long id, @RequestBody @Valid ActiveInput input) {
        accounts.actor(authentication, SUPER_ADMIN);
        return accounts.changeActive(id, input.active());
    }
}
