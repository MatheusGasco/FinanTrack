
package com.gestaofinanceira.modules.passwordreset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class PasswordResetControllerTest {

    private PasswordResetService passwordResetService;
    private PasswordResetController controller;

    @BeforeEach
    void setUp() {
        passwordResetService = mock(PasswordResetService.class);
        controller = new PasswordResetController(passwordResetService);
    }

    @Test
    void deveSolicitarRedefinicaoDeSenha() {
        PasswordResetRequest request = new PasswordResetRequest();
        request.setEmail("teste@email.com");

        ResponseEntity<Map<String, String>> response =
                controller.requestPasswordReset(request);

        verify(passwordResetService).requestPasswordReset("teste@email.com");

        assertEquals(200, response.getStatusCode().value());
        assertEquals(
                "Se o e-mail estiver cadastrado, enviaremos instruções para redefinir sua senha.",
                response.getBody().get("message")
        );
    }

    @Test
    void deveConfirmarRedefinicaoDeSenha() {
        PasswordResetConfirmRequest request = new PasswordResetConfirmRequest();
        request.setToken("token-teste");
        request.setNewPassword("NovaSenha123!");

        ResponseEntity<Map<String, String>> response =
                controller.confirmPasswordReset(request);

        verify(passwordResetService).resetPassword(
                "token-teste",
                "NovaSenha123!"
        );

        assertEquals(200, response.getStatusCode().value());
        assertEquals(
                "Senha redefinida com sucesso. Você já pode entrar com sua nova senha.",
                response.getBody().get("message")
        );
    }
}
