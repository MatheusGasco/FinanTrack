
package com.gestaofinanceira.modules.user;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void deveCriarUsuarioComConstrutorVazio() {
        User user = new User();

        assertNull(user.getId());
        assertNull(user.getName());
        assertNull(user.getEmail());
        assertNull(user.getGoogleId());
        assertNull(user.getPassword());
        assertEquals(Role.ROLE_USER, user.getRole());
        assertTrue(user.getEmailVerified());
        assertNull(user.getCreatedAt());
        assertNull(user.getUpdatedAt());
    }

    @Test
    void deveCriarUsuarioComConstrutorCompleto() {
        UUID id = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime updatedAt = createdAt.plusDays(1);

        User user = new User(
                id,
                "Matheus",
                "matheus@email.com",
                "senha123",
                Role.ROLE_ADMIN,
                createdAt,
                updatedAt
        );

        assertEquals(id, user.getId());
        assertEquals("Matheus", user.getName());
        assertEquals("matheus@email.com", user.getEmail());
        assertEquals("senha123", user.getPassword());
        assertEquals(Role.ROLE_ADMIN, user.getRole());
        assertEquals(createdAt, user.getCreatedAt());
        assertEquals(updatedAt, user.getUpdatedAt());
        assertTrue(user.getEmailVerified());
    }

    @Test
    void deveUsarRoleUsuarioQuandoConstrutorReceberRoleNula() {
        User user = new User(
                UUID.randomUUID(),
                "Matheus",
                "matheus@email.com",
                "senha123",
                null,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        assertEquals(Role.ROLE_USER, user.getRole());
    }

    @Test
    void deveCriarUsuarioComBuilderCompleto() {
        UUID id = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime updatedAt = createdAt.plusDays(1);

        User user = User.builder()
                .id(id)
                .name("Matheus")
                .email("matheus@email.com")
                .googleId("google-123")
                .password("senha123")
                .role(Role.ROLE_ADMIN)
                .emailVerified(false)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();

        assertEquals(id, user.getId());
        assertEquals("Matheus", user.getName());
        assertEquals("matheus@email.com", user.getEmail());
        assertEquals("google-123", user.getGoogleId());
        assertEquals("senha123", user.getPassword());
        assertEquals(Role.ROLE_ADMIN, user.getRole());
        assertFalse(user.getEmailVerified());
        assertEquals(createdAt, user.getCreatedAt());
        assertEquals(updatedAt, user.getUpdatedAt());
    }

    @Test
    void deveUsarValoresPadraoNoBuilder() {
        User user = User.builder()
                .name("Matheus")
                .email("matheus@email.com")
                .password("senha123")
                .build();

        assertEquals(Role.ROLE_USER, user.getRole());
        assertTrue(user.getEmailVerified());
        assertNull(user.getGoogleId());
    }

    @Test
    void devePermitirAlterarTodosOsAtributos() {
        User user = new User();

        UUID id = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime updatedAt = createdAt.plusDays(1);

        user.setId(id);
        user.setName("Novo nome");
        user.setEmail("novo@email.com");
        user.setGoogleId("google-456");
        user.setPassword("novaSenha");
        user.setRole(Role.ROLE_ADMIN);
        user.setEmailVerified(false);
        user.setCreatedAt(createdAt);
        user.setUpdatedAt(updatedAt);

        assertEquals(id, user.getId());
        assertEquals("Novo nome", user.getName());
        assertEquals("novo@email.com", user.getEmail());
        assertEquals("google-456", user.getGoogleId());
        assertEquals("novaSenha", user.getPassword());
        assertEquals(Role.ROLE_ADMIN, user.getRole());
        assertFalse(user.getEmailVerified());
        assertEquals(createdAt, user.getCreatedAt());
        assertEquals(updatedAt, user.getUpdatedAt());
    }

    @Test
    void deveRetornarEmailComoUsername() {
        User user = new User();
        user.setEmail("matheus@email.com");

        assertEquals("matheus@email.com", user.getUsername());
    }

    @Test
    void deveRetornarAutoridadeDoUsuario() {
        User user = new User();
        user.setRole(Role.ROLE_USER);

        Collection<? extends GrantedAuthority> authorities =
                user.getAuthorities();

        assertEquals(1, authorities.size());
        assertEquals("ROLE_USER", authorities.iterator().next().getAuthority());
    }

    @Test
    void deveRetornarAutoridadeAdmin() {
        User user = new User();
        user.setRole(Role.ROLE_ADMIN);

        Collection<? extends GrantedAuthority> authorities =
                user.getAuthorities();

        assertEquals(1, authorities.size());
        assertEquals("ROLE_ADMIN", authorities.iterator().next().getAuthority());
    }

    @Test
    void deveUsarRoleUsuarioQuandoRoleForNulaAoBuscarAutoridades() {
        User user = new User();
        user.setRole(null);

        Collection<? extends GrantedAuthority> authorities =
                user.getAuthorities();

        assertEquals(1, authorities.size());
        assertEquals("ROLE_USER", authorities.iterator().next().getAuthority());
    }

    @Test
    void deveRetornarContaComoValida() {
        User user = new User();

        assertTrue(user.isAccountNonExpired());
        assertTrue(user.isAccountNonLocked());
        assertTrue(user.isCredentialsNonExpired());
    }

    @Test
    void deveRetornarUsuarioHabilitadoQuandoEmailEstiverVerificado() {
        User user = new User();
        user.setEmailVerified(true);

        assertTrue(user.isEnabled());
    }

    @Test
    void deveRetornarUsuarioDesabilitadoQuandoEmailNaoEstiverVerificado() {
        User user = new User();
        user.setEmailVerified(false);

        assertFalse(user.isEnabled());
    }

    @Test
    void deveRetornarUsuarioDesabilitadoQuandoEmailVerificadoForNulo() {
        User user = new User();
        user.setEmailVerified(null);

        assertFalse(user.isEnabled());
    }
}
