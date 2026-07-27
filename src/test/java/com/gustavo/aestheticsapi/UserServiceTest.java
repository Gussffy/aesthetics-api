package com.gustavo.aestheticsapi;

import com.gustavo.aestheticsapi.domain.entity.User;
import com.gustavo.aestheticsapi.domain.enums.UserRole;
import com.gustavo.aestheticsapi.dto.UserRequestDTO;
import com.gustavo.aestheticsapi.dto.UserResponseDTO;
import com.gustavo.aestheticsapi.exception.ResourceNotFoundException;
import com.gustavo.aestheticsapi.repository.UserRepository;
import com.gustavo.aestheticsapi.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    // Teste para verificar se um usuário é criado com sucesso como CLIENT
    @Test
    void should_create_user_successfully() {
        UserRequestDTO request = new UserRequestDTO(
                "Cliente teste",
                "client@email.com",
                "password123"
        );

        User fakeUser = new User();
        fakeUser.setId(1L);
        fakeUser.setName("Cliente teste");
        fakeUser.setEmail("client@email.com");
        fakeUser.setPassword("encodedPassword");
        fakeUser.setRole(UserRole.CLIENT);

        when(passwordEncoder.encode(request.password())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(fakeUser);

        UserResponseDTO response = userService.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Cliente teste");
        assertThat(response.email()).isEqualTo("client@email.com");
        assertThat(response.role()).isEqualTo(UserRole.CLIENT);
    }

    // Teste para verificar se um usuário é atualizado com sucesso
    @Test
    void should_update_user_successfully() {
        UserRequestDTO request = new UserRequestDTO(
                "Novo Nome",
                "novo@email.com",
                "newpass"
        );

        User existing = new User();
        existing.setId(10L);
        existing.setName("Antigo");
        existing.setEmail("old@email.com");
        existing.setRole(UserRole.CLIENT);

        when(userRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(passwordEncoder.encode(request.password())).thenReturn("encodedNewPass");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponseDTO response = userService.update(10L, request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("Novo Nome");
        assertThat(response.email()).isEqualTo("novo@email.com");
        assertThat(response.role()).isEqualTo(UserRole.CLIENT);
    }

    // Teste para verificar se todos os usuários são retornados
    @Test
    void should_find_all_users() {
        User user = new User();
        user.setId(1L);
        user.setName("User 1");
        user.setEmail("user1@email.com");
        user.setRole(UserRole.CLIENT);

        when(userRepository.findAll()).thenReturn(List.of(user));

        List<UserResponseDTO> response = userService.findAll();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).email()).isEqualTo("user1@email.com");
    }

    // Teste para verificar se um usuário é deletado com sucesso
    @Test
    void should_delete_user_successfully() {
        when(userRepository.existsById(20L)).thenReturn(true);

        userService.delete(20L);

        verify(userRepository).deleteById(20L);
    }

    // Teste para verificar se a exceção é lançada quando o usuário não é encontrado
    @Test
    void should_throw_exception_when_user_not_found() {

        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            userService.findById(99L);
        });
    }
}
