package com.gustavo.aestheticsapi.controller;

import com.gustavo.aestheticsapi.dto.BookingDtos.*;
import com.gustavo.aestheticsapi.service.BookingWorkspaceService;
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

import static com.gustavo.aestheticsapi.domain.enums.UserRole.OWNER;

@RestController
@RequestMapping("/web")
@RequiredArgsConstructor
public class WebCatalogController {
    private final BookingWorkspaceService workspace;
    private final WebBookingService bookings;
    private final WebAccountsService accounts;

    @GetMapping("/public/establishments")
    public List<PublicStudio> studios() { return workspace.studios(); }

    @GetMapping("/public/establishments/{slug}")
    public Catalog catalog(@PathVariable String slug) { return workspace.catalog(slug); }

    @GetMapping("/public/establishments/{slug}/slots")
    public List<LocalDateTime> slots(@PathVariable String slug, @RequestParam Long branchId,
                                     @RequestParam Long serviceId, @RequestParam LocalDate day) {
        return bookings.slots(slug, branchId, serviceId, day);
    }

    @GetMapping("/owner/settings")
    @PreAuthorize("hasRole('OWNER')")
    public OwnerSetup settings(Authentication auth) { return workspace.settings(accounts.actor(auth, OWNER)); }

    @PostMapping("/owner/branches")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('OWNER')")
    public BranchView createBranch(Authentication auth, @RequestBody @Valid BranchInput input) {
        return workspace.saveBranch(accounts.actor(auth, OWNER), null, input);
    }

    @PutMapping("/owner/branches/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public BranchView updateBranch(Authentication auth, @PathVariable Long id, @RequestBody @Valid BranchInput input) {
        return workspace.saveBranch(accounts.actor(auth, OWNER), id, input);
    }

    @PostMapping("/owner/services")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('OWNER')")
    public ServiceView createService(Authentication auth, @RequestBody @Valid ServiceInput input) {
        return workspace.saveService(accounts.actor(auth, OWNER), null, input);
    }

    @PutMapping("/owner/services/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public ServiceView updateService(Authentication auth, @PathVariable Long id, @RequestBody @Valid ServiceInput input) {
        return workspace.saveService(accounts.actor(auth, OWNER), id, input);
    }

    @PutMapping("/owner/branches/{branchId}/services/{serviceId}")
    @PreAuthorize("hasRole('OWNER')")
    public BranchView setLink(Authentication auth, @PathVariable Long branchId, @PathVariable Long serviceId,
                              @RequestBody @Valid ActiveInput input) {
        return workspace.setLink(accounts.actor(auth, OWNER), branchId, serviceId, input.active());
    }
}
