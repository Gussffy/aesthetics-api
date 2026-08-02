package com.gustavo.aestheticsapi;

import com.gustavo.aestheticsapi.domain.entity.User;
import com.gustavo.aestheticsapi.dto.AuthRequestDTO;
import com.gustavo.aestheticsapi.dto.AuthResponseDTO;
import com.gustavo.aestheticsapi.dto.FirstAccessRequestDTO;
import com.gustavo.aestheticsapi.exception.ConflictException;
import com.gustavo.aestheticsapi.exception.ResourceNotFoundException;
import com.gustavo.aestheticsapi.repository.UserRepository;
import com.gustavo.aestheticsapi.security.JwtService;
import com.gustavo.aestheticsapi.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void should_login_and_return_jwt_token() {
        AuthRequestDTO request = new AuthRequestDTO("user@email.com", "123456");
        User user = new User();
        user.setId(1L);
        user.setEmail("user@email.com");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        when(userRepository.findByEmail("user@email.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token");

        AuthResponseDTO response = authService.login(request);

        assertThat(response.token()).isEqualTo("jwt-token");

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("user@email.com");
        assertThat(captor.getValue().getCredentials()).isEqualTo("123456");
    }

    @Test
    void should_throw_when_user_not_found_after_authentication() {
        AuthRequestDTO request = new AuthRequestDTO("missing@email.com", "123456");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        when(userRepository.findByEmail("missing@email.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> authService.login(request));
    }

    @Test
    void should_complete_first_access_and_return_token() {
        FirstAccessRequestDTO request = new FirstAccessRequestDTO("owner@email.com", "novaSenha123");

        User user = new User();
        user.setId(1L);
        user.setEmail("owner@email.com");
        user.setFirstAccess(true);

        when(userRepository.findByEmail("owner@email.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("novaSenha123")).thenReturn("encodedPassword");
        when(jwtService.generateToken(user)).thenReturn("jwt-token");

        AuthResponseDTO response = authService.completeFirstAccess(request);

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(user.getPassword()).isEqualTo("encodedPassword");
        assertThat(user.getFirstAccess()).isFalse();
        verify(userRepository).save(user);
    }

    @Test
    void should_throw_conflict_when_first_access_already_completed() {
        FirstAccessRequestDTO request = new FirstAccessRequestDTO("owner@email.com", "novaSenha123");

        User user = new User();
        user.setId(1L);
        user.setEmail("owner@email.com");
        user.setFirstAccess(false);

        when(userRepository.findByEmail("owner@email.com")).thenReturn(Optional.of(user));

        assertThrows(ConflictException.class, () -> authService.completeFirstAccess(request));
    }

    @Test
    void should_throw_when_user_not_found_on_first_access() {
        FirstAccessRequestDTO request = new FirstAccessRequestDTO("missing@email.com", "novaSenha123");

        when(userRepository.findByEmail("missing@email.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> authService.completeFirstAccess(request));
    }
}

