package com.gustavo.aestheticsapi.controller;

import com.gustavo.aestheticsapi.domain.entity.User;
import com.gustavo.aestheticsapi.dto.AuthRequestDTO;
import com.gustavo.aestheticsapi.dto.BookingDtos.Activation;
import com.gustavo.aestheticsapi.dto.BookingDtos.Registration;
import com.gustavo.aestheticsapi.dto.WebSessionResponseDTO;
import com.gustavo.aestheticsapi.domain.enums.UserRole;
import com.gustavo.aestheticsapi.security.CustomUserDetailService;
import com.gustavo.aestheticsapi.service.WebAccountsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/web/auth")
@RequiredArgsConstructor
public class WebSessionController {

    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailService users;
    private final HttpSessionSecurityContextRepository webSecurityContext;
    private final HttpSessionCsrfTokenRepository webCsrfTokens;
    private final WebAccountsService accounts;

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @PostMapping("/session")
    public WebSessionResponseDTO login(
            @RequestBody @Valid AuthRequestDTO credentials,
            HttpServletRequest request,
            HttpServletResponse response) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                    credentials.email().trim(), credentials.password()));
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        User user = (User) authentication.getPrincipal();
        if (user.getRole() == UserRole.OWNER && Boolean.TRUE.equals(user.getFirstAccess())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        request.getSession();
        request.changeSessionId();
        webCsrfTokens.saveToken(null, request, response);

        // Store the account identity without its password hash or JPA relationships.
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                user.getUsername(), null, user.getAuthorities()));
        webSecurityContext.saveContext(context, request, response);

        return sessionView(user);
    }

    @GetMapping("/session")
    public WebSessionResponseDTO currentSession(Authentication authentication) {
        try {
            return sessionView(users.loadUserByUsername(authentication.getName()));
        } catch (UsernameNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@RequestBody @Valid Registration input) {
        accounts.register(input);
    }

    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activate(@RequestBody @Valid Activation input) {
        accounts.activate(input);
    }

    private WebSessionResponseDTO sessionView(User user) {
        Long establishmentId = user.getEstablishment() == null ? null : user.getEstablishment().getId();
        return new WebSessionResponseDTO(user.getId(), user.getName(), user.getRole(), establishmentId);
    }
}
