
package com.gestaofinanceira.modules.auth;

import com.gestaofinanceira.modules.user.Role;
import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.modules.verification.EmailVerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private EmailVerificationService emailVerificationService;

    @InjectMocks
    private AuthController authController;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(UUID.randomUUID())
                .name("Matheus Gasco")
                .email("matheus@email.com")
                .password("senha-criptografada")
                .role(Role.ROLE_USER)
                .emailVerified(true)
                .build();
    }

    @Test
    void deveRegistrarUsuarioComStatusCreated() {
        RegisterRequest request = new RegisterRequest(
                "Matheus",
                "matheus@email.com",
                "123456"
        );

        RegisterResponse serviceResponse =
                RegisterResponse.of("Cadastro realizado!");

        when(authService.register(request)).thenReturn(serviceResponse);

        ResponseEntity<RegisterResponse> response =
                authController.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(serviceResponse, response.getBody());

        verify(authService).register(request);
    }

    @Test
    void deveRealizarLoginComStatusOk() {
        LoginRequest request = new LoginRequest(
                "matheus@email.com",
                "123456"
        );

        AuthResponse serviceResponse =
                AuthResponse.of("jwt-teste", UserDTO.fromEntity(user));

        when(authService.login(request)).thenReturn(serviceResponse);

        ResponseEntity<AuthResponse> response =
                authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(serviceResponse, response.getBody());

        verify(authService).login(request);
    }

    @Test
    void deveRealizarLoginGoogleComStatusOk() {
        Map<String, String> request =
                Map.of("credential", "credencial-google");

        AuthResponse serviceResponse =
                AuthResponse.of("jwt-google", UserDTO.fromEntity(user));

        when(authService.googleLogin("credencial-google"))
                .thenReturn(serviceResponse);

        ResponseEntity<AuthResponse> response =
                authController.googleLogin(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(serviceResponse, response.getBody());

        verify(authService).googleLogin("credencial-google");
    }

    @Test
    void deveReenviarVerificacaoComStatusOk() {
        Map<String, String> request =
                Map.of("email", "matheus@email.com");

        ResponseEntity<Map<String, String>> response =
                authController.resendVerification(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(
                "Novo link de confirmação gerado. Verifique seu e-mail.",
                response.getBody().get("message")
        );

        verify(authService).resendVerification("matheus@email.com");
    }

    @Test
    void deveConfirmarEmailComStatusOk() {
        Map<String, String> request =
                Map.of("token", "token-de-confirmacao");

        ResponseEntity<Map<String, String>> response =
                authController.verifyEmail(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(
                "E-mail confirmado com sucesso! Você já pode fazer login.",
                response.getBody().get("message")
        );

        verify(emailVerificationService).verifyEmail(
                "token-de-confirmacao"
        );
    }

    @Test
    void deveRetornarUsuarioAutenticado() {
        ResponseEntity<UserDTO> response =
                authController.getCurrentUser(user);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(user.getId(), response.getBody().getId());
        assertEquals(user.getName(), response.getBody().getName());
        assertEquals(user.getEmail(), response.getBody().getEmail());
        assertEquals(user.getRole(), response.getBody().getRole());
    }

    @Test
    void deveExtrairCredencialGoogleDaRequisicao() {
        Map<String, String> request =
                Map.of("credential", "outra-credencial");

        when(authService.googleLogin("outra-credencial"))
                .thenReturn(AuthResponse.of("token", UserDTO.fromEntity(user)));

        authController.googleLogin(request);

        verify(authService).googleLogin("outra-credencial");
    }

    @Test
    void deveExtrairEmailDaRequisicaoDeReenvio() {
        Map<String, String> request =
                Map.of("email", "outro@email.com");

        authController.resendVerification(request);

        verify(authService).resendVerification("outro@email.com");
    }
}
