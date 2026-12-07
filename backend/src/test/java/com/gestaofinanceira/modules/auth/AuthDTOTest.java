package com.gestaofinanceira.modules.auth;

import com.gestaofinanceira.modules.user.Role;
import com.gestaofinanceira.modules.user.User;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuthDTOTest {

    @Test
    void deveCriarAuthResponsePeloMetodoOf() {
        UserDTO user = new UserDTO();
        AuthResponse response = AuthResponse.of("token-teste", user);

        assertEquals("token-teste", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertSame(user, response.getUser());
    }

    @Test
    void deveTestarConstrutoresEGettersDaAuthResponse() {
        UserDTO user = new UserDTO();
        AuthResponse response = new AuthResponse();

        response.setToken("token");
        response.setTokenType("Bearer");
        response.setUser(user);

        assertEquals("token", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertSame(user, response.getUser());

        AuthResponse outra = new AuthResponse("abc", "Custom", user);

        assertEquals("abc", outra.getToken());
        assertEquals("Custom", outra.getTokenType());
        assertSame(user, outra.getUser());
    }

    @Test
    void deveCriarRegisterResponsePeloMetodoOf() {
        RegisterResponse response =
                RegisterResponse.of("Cadastro realizado");

        assertEquals("Cadastro realizado", response.getMessage());
    }

    @Test
    void deveTestarConstrutoresEGettersDaRegisterResponse() {
        RegisterResponse response = new RegisterResponse();

        response.setMessage("Mensagem de teste");

        assertEquals("Mensagem de teste", response.getMessage());

        RegisterResponse outra = new RegisterResponse("Sucesso");

        assertEquals("Sucesso", outra.getMessage());
    }

    @Test
    void deveConverterUserParaUserDTO() {
        UUID id = UUID.randomUUID();

        User user = User.builder()
                .name("Usuário Teste")
                .email("teste@email.com")
                .role(Role.ROLE_USER)
                .build();

        user.setId(id);

        UserDTO dto = UserDTO.fromEntity(user);

        assertEquals(id, dto.getId());
        assertEquals("Usuário Teste", dto.getName());
        assertEquals("teste@email.com", dto.getEmail());
        assertEquals(Role.ROLE_USER, dto.getRole());
    }

    @Test
    void deveTestarConstrutoresEGettersDaUserDTO() {
        UUID id = UUID.randomUUID();

        UserDTO dto = new UserDTO();

        dto.setId(id);
        dto.setName("Maria");
        dto.setEmail("maria@email.com");
        dto.setRole(Role.ROLE_USER);

        assertEquals(id, dto.getId());
        assertEquals("Maria", dto.getName());
        assertEquals("maria@email.com", dto.getEmail());
        assertEquals(Role.ROLE_USER, dto.getRole());

        UserDTO outro = new UserDTO(
                id, "João", "joao@email.com", Role.ROLE_USER);

        assertEquals(id, outro.getId());
        assertEquals("João", outro.getName());
        assertEquals("joao@email.com", outro.getEmail());
        assertEquals(Role.ROLE_USER, outro.getRole());
    }
}