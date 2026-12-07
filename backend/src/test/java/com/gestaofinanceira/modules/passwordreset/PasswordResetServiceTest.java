
package com.gestaofinanceira.modules.passwordreset;

import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.modules.user.UserRepository;
import com.gestaofinanceira.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class PasswordResetServiceTest {

    private PasswordResetTokenRepository tokenRepository;
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private PasswordResetService service;
    private MockRestServiceServer server;

    private User user;

    @BeforeEach
    void setUp() {
        tokenRepository = mock(PasswordResetTokenRepository.class);
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);

        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();

        service = new PasswordResetService(
                tokenRepository,
                userRepository,
                builder,
                passwordEncoder
        );

        ReflectionTestUtils.setField(
                service, "frontendUrl", "http://localhost:5173"
        );
        ReflectionTestUtils.setField(service, "expirationHours", 24L);
        ReflectionTestUtils.setField(service, "showVerificationLink", true);
        ReflectionTestUtils.setField(service, "brevoApiKey", "");
        ReflectionTestUtils.setField(service, "senderEmail", "");
        ReflectionTestUtils.setField(service, "senderName", "FinanTrack");

        user = User.builder()
                .id(UUID.randomUUID())
                .name("Usuario Teste")
                .email("teste@email.com")
                .password("senha-antiga")
                .build();
    }

    @Test
    void naoDeveSolicitarRecuperacaoComEmailNulo() {
        service.requestPasswordReset(null);

        verifyNoInteractions(userRepository);
        verifyNoInteractions(tokenRepository);
    }

    @Test
    void naoDeveSolicitarRecuperacaoComEmailVazio() {
        service.requestPasswordReset("   ");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(tokenRepository);
    }

    @Test
    void naoDeveCriarTokenQuandoUsuarioNaoExistir() {
        when(userRepository.findByEmail("inexistente@email.com"))
                .thenReturn(Optional.empty());

        service.requestPasswordReset("inexistente@email.com");

        verify(userRepository).findByEmail("inexistente@email.com");
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void deveCriarTokenEExcluirTokensAnteriores() {
        when(userRepository.findByEmail("teste@email.com"))
                .thenReturn(Optional.of(user));

        service.requestPasswordReset("  TESTE@EMAIL.COM  ");

        verify(userRepository).findByEmail("teste@email.com");
        verify(tokenRepository).deleteByUserId(user.getId());

        verify(tokenRepository).save(argThat(token ->
                token.getUser().equals(user)
                && token.getTokenHash().length() == 64
                && token.getExpiresAt().isAfter(LocalDateTime.now())
        ));
    }

    @Test
    void deveLancarErroQuandoBrevoNaoEstiverConfiguradaEmProducao() {
        ReflectionTestUtils.setField(service, "showVerificationLink", false);

        when(userRepository.findByEmail("teste@email.com"))
                .thenReturn(Optional.of(user));

        assertThrows(
                IllegalStateException.class,
                () -> service.requestPasswordReset("teste@email.com")
        );

        verify(tokenRepository).save(any(PasswordResetToken.class));
    }

    @Test
    void deveLancarErroQuandoEmailDoRemetenteNaoEstiverConfigurado() {
        ReflectionTestUtils.setField(service, "showVerificationLink", false);
        ReflectionTestUtils.setField(service, "brevoApiKey", "chave-teste");

        when(userRepository.findByEmail("teste@email.com"))
                .thenReturn(Optional.of(user));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.requestPasswordReset("teste@email.com")
        );

        assertTrue(exception.getMessage().contains("BREVO_SENDER_EMAIL"));
    }

    @Test
    void deveEnviarEmailPelaBrevoComSucesso() {
        ReflectionTestUtils.setField(service, "showVerificationLink", false);
        ReflectionTestUtils.setField(service, "brevoApiKey", "chave-teste");
        ReflectionTestUtils.setField(
                service, "senderEmail", "contato@finantrack.com"
        );

        when(userRepository.findByEmail("teste@email.com"))
                .thenReturn(Optional.of(user));

        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "chave-teste"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess());

        assertDoesNotThrow(
                () -> service.requestPasswordReset("teste@email.com")
        );

        server.verify();
    }

    @Test
    void deveEscaparCaracteresEspeciaisNoHtmlDoEmail() {
        ReflectionTestUtils.setField(service, "showVerificationLink", false);
        ReflectionTestUtils.setField(service, "brevoApiKey", "chave-teste");
        ReflectionTestUtils.setField(
                service, "senderEmail", "contato@finantrack.com"
        );

        user.setName("<script>Teste & Usuario</script>");

        when(userRepository.findByEmail("teste@email.com"))
                .thenReturn(Optional.of(user));

        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "&lt;script&gt;Teste &amp; Usuario&lt;/script&gt;"
                        )
                ))
                .andRespond(withSuccess());

        service.requestPasswordReset("teste@email.com");

        server.verify();
    }

    @Test
    void naoDeveRedefinirSenhaComTokenNulo() {
        assertThrows(
                BusinessException.class,
                () -> service.resetPassword(null, "senha1234")
        );

        verifyNoInteractions(tokenRepository);
    }

    @Test
    void naoDeveRedefinirSenhaComTokenVazio() {
        assertThrows(
                BusinessException.class,
                () -> service.resetPassword("   ", "senha1234")
        );

        verifyNoInteractions(tokenRepository);
    }

    @Test
    void naoDeveRedefinirSenhaComSenhaMenorQueOitoCaracteres() {
        assertThrows(
                BusinessException.class,
                () -> service.resetPassword("token-valido", "1234567")
        );

        verifyNoInteractions(tokenRepository);
    }

    @Test
    void naoDeveRedefinirSenhaQuandoTokenNaoExistir() {
        String rawToken = "token-inexistente";

        when(tokenRepository.findByTokenHash(hash(rawToken)))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> service.resetPassword(rawToken, "senha1234")
        );

        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void naoDeveRedefinirSenhaQuandoTokenJaFoiUtilizado() {
        String rawToken = "token-utilizado";

        PasswordResetToken token = new PasswordResetToken(
                hash(rawToken),
                user,
                LocalDateTime.now().plusHours(1)
        );

        token.setUsedAt(LocalDateTime.now());

        when(tokenRepository.findByTokenHash(hash(rawToken)))
                .thenReturn(Optional.of(token));

        assertThrows(
                BusinessException.class,
                () -> service.resetPassword(rawToken, "senha1234")
        );

        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void naoDeveRedefinirSenhaQuandoTokenEstiverExpirado() {
        String rawToken = "token-expirado";

        PasswordResetToken token = new PasswordResetToken(
                hash(rawToken),
                user,
                LocalDateTime.now().minusHours(1)
        );

        when(tokenRepository.findByTokenHash(hash(rawToken)))
                .thenReturn(Optional.of(token));

        assertThrows(
                BusinessException.class,
                () -> service.resetPassword(rawToken, "senha1234")
        );

        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void deveRedefinirSenhaComTokenValido() {
        String rawToken = "token-valido";
        String novaSenha = "senha-nova-123";
        String senhaCriptografada = "senha-criptografada";

        PasswordResetToken token = new PasswordResetToken(
                hash(rawToken),
                user,
                LocalDateTime.now().plusHours(1)
        );

        when(tokenRepository.findByTokenHash(hash(rawToken)))
                .thenReturn(Optional.of(token));

        when(passwordEncoder.encode(novaSenha))
                .thenReturn(senhaCriptografada);

        service.resetPassword(rawToken, novaSenha);

        assertEquals(senhaCriptografada, user.getPassword());
        assertNotNull(token.getUsedAt());

        verify(passwordEncoder).encode(novaSenha);
    }

    private String hash(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));

            StringBuilder result = new StringBuilder();

            for (byte b : bytes) {
                result.append(String.format("%02x", b));
            }

            return result.toString();

        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
