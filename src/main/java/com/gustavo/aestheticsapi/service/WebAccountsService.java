package com.gustavo.aestheticsapi.service;

import com.gustavo.aestheticsapi.domain.entity.Establishment;
import com.gustavo.aestheticsapi.domain.entity.User;
import com.gustavo.aestheticsapi.domain.enums.UserRole;
import com.gustavo.aestheticsapi.dto.BookingDtos.*;
import com.gustavo.aestheticsapi.exception.*;
import com.gustavo.aestheticsapi.repository.EstablishmentRepository;
import com.gustavo.aestheticsapi.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class WebAccountsService {
    private final EstablishmentRepository establishments;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final SecureRandom random = new SecureRandom();

    @Transactional(readOnly = true)
    public User actor(Authentication authentication, UserRole... allowed) {
        return users.findByEmail(authentication.getName())
                .filter(user -> Arrays.asList(allowed).contains(user.getRole()))
                .filter(user -> !Boolean.TRUE.equals(user.getFirstAccess()) || user.getRole() == UserRole.SUPER_ADMIN)
                .orElseThrow(() -> new AccessDeniedException("Acesso restrito."));
    }

    @Transactional
    public void register(Registration input) {
        String email = availableEmail(input.email());
        User user = new User();
        user.setName(input.name().trim());
        user.setEmail(email);
        user.setPassword(encodePassword(input.password()));
        user.setFirstAccess(false);
        user.setRole(UserRole.CLIENT);
        users.save(user);
    }

    @Transactional(readOnly = true)
    public List<EstablishmentView> list() {
        return establishments.findAll().stream().sorted(Comparator.comparing(Establishment::getName))
                .map(establishment -> view(establishment, owner(establishment.getId()).orElse(null)))
                .toList();
    }

    @Transactional
    public Invitation create(EstablishmentInput input) {
        String email = availableEmail(input.ownerEmail());
        String name = input.name().trim();
        if (establishments.existsBySlug(input.slug()) || establishments.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Já existe um estabelecimento com esse nome ou endereço.");
        }

        Establishment establishment = new Establishment();
        establishment.setName(name);
        establishment.setSlug(input.slug());
        establishment.setOwnerEmail(email);
        establishments.save(establishment);

        User user = new User();
        user.setName(input.ownerName().trim());
        user.setEmail(email);
        user.setPassword(passwords.encode(randomToken()));
        user.setRole(UserRole.OWNER);
        user.setEstablishment(establishment);
        user.setFirstAccess(true);
        String token = issueToken(user);
        users.save(user);
        return new Invitation(view(establishment, user), token);
    }

    @Transactional
    public Invitation reinvite(Long id) {
        Establishment establishment = findEstablishment(id);
        Long accountId = users.findAccountIds(id, UserRole.OWNER).stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Dono não encontrado."));
        User user = users.lockAccount(accountId).orElseThrow(this::invalidInvitation);
        if (!Boolean.TRUE.equals(user.getFirstAccess())) {
            throw new ConflictException("O dono já concluiu o primeiro acesso.");
        }
        return new Invitation(view(establishment, user), issueToken(user));
    }

    @Transactional
    public EstablishmentView changeActive(Long id, boolean active) {
        Establishment establishment = findEstablishment(id);
        establishment.setActive(active);
        return view(establishment, owner(id).orElse(null));
    }

    @Transactional
    public void activate(Activation input) {
        String hash = hash(input.token());
        Long accountId = users.findInvitedAccountId(hash).orElseThrow(this::invalidInvitation);
        User user = users.lockAccount(accountId).orElseThrow(this::invalidInvitation);
        if (!hash.equals(user.getOwnerInviteHash()) || !Boolean.TRUE.equals(user.getFirstAccess())
                || user.getOwnerInviteExpiresAt() == null || !user.getOwnerInviteExpiresAt().isAfter(Instant.now())) {
            throw invalidInvitation();
        }
        user.setPassword(encodePassword(input.password()));
        user.setFirstAccess(false);
        user.setOwnerInviteHash(null);
        user.setOwnerInviteExpiresAt(null);
    }

    private AppointmentException invalidInvitation() {
        return new AppointmentException("Convite inválido ou expirado. Peça um novo link ao administrador.");
    }

    private String availableEmail(String value) {
        String email = value.trim().toLowerCase(Locale.ROOT);
        if (users.findByEmailIgnoreCase(email).isPresent()) throw new ConflictException("Este e-mail já está cadastrado.");
        return email;
    }

    private String encodePassword(String value) {
        if (value.getBytes(StandardCharsets.UTF_8).length > 72) throw new AppointmentException("Senha muito longa.");
        return passwords.encode(value);
    }

    private Optional<User> owner(Long id) {
        return users.findByEstablishmentIdAndRole(id, UserRole.OWNER).stream().findFirst();
    }

    private Establishment findEstablishment(Long id) {
        return establishments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Estabelecimento não encontrado."));
    }

    private EstablishmentView view(Establishment establishment, User user) {
        return new EstablishmentView(establishment.getId(), establishment.getName(), establishment.getSlug(),
                user == null ? null : user.getName(), user == null ? establishment.getOwnerEmail() : user.getEmail(),
                Boolean.TRUE.equals(establishment.getActive()), user != null && Boolean.TRUE.equals(user.getFirstAccess()));
    }

    private String issueToken(User user) {
        String token = randomToken();
        user.setOwnerInviteHash(hash(token));
        user.setOwnerInviteExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
        return token;
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
