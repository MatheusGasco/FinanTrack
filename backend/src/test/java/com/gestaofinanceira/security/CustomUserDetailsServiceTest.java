
package com.gestaofinanceira.security;

import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.modules.user.UserRepository;
import com.gestaofinanceira.modules.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomUserDetailsServiceTest {

    private UserRepository userRepository;
    private CustomUserDetailsService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        service = new CustomUserDetailsService(userRepository);
    }

    @Test
    void deveCarregarUsuarioPeloEmail() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .name("Usuario Teste")
                .email("teste@email.com")
                .password("senha-criptografada")
                .role(Role.ROLE_USER)
                .emailVerified(true)
                .build();

        when(userRepository.findByEmail("teste@email.com"))
                .thenReturn(Optional.of(user));

        UserDetails result = service.loadUserByUsername("teste@email.com");

        assertSame(user, result);
        assertEquals("teste@email.com", result.getUsername());
        assertEquals("senha-criptografada", result.getPassword());

        verify(userRepository).findByEmail("teste@email.com");
    }

    @Test
    void deveLancarExcecaoQuandoUsuarioNaoForEncontrado() {
        when(userRepository.findByEmail("inexistente@email.com"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername("inexistente@email.com")
        );

        assertEquals(
                "Usuário não encontrado com o e-mail: inexistente@email.com",
                exception.getMessage()
        );

        verify(userRepository).findByEmail("inexistente@email.com");
    }
}
