
package com.gestaofinanceira.modules.verification;

import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    @Mock
    private EmailVerificationTokenRepository tokenRepository;

    private EmailVerificationService service;
    private MockRestServiceServer server;

    private User user;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();

        server = MockRestServiceServer.bindTo(builder).build();

        service = new EmailVerificationService(tokenRepository, builder);

        ReflectionTestUtils.setField(
                service, "showVerificationLink", true
        );
        ReflectionTestUtils.setField(
                service, "frontendUrl", "https://finantrack.test/confirm"
        );
        ReflectionTestUtils.setField(
                service, "expirationHours", 24L
        );
        ReflectionTestUtils.setField(
                service, "brevoApiKey", ""
        );
        ReflectionTestUtils.setField(
                service, "senderEmail", ""
        );
        ReflectionTestUtils.setField(
                service, "senderName", "FinanTrack"
        );

        user = User.builder()
                .id(UUID.randomUUID())
                .name("Matheus")
                .email("matheus@example.com")
                .password("senha-hash")
                .emailVerified(false)
                .build();
    }

    @Test
    void deveCriarLinkDeVerificacaoNoAmbienteLocal() {
        ArgumentCaptor<EmailVerificationToken> captor =
                ArgumentCaptor.forClass(EmailVerificationToken.class);

        LocalDateTime inicio = LocalDateTime.now();

        String link = service.createVerificationLink(user);

        LocalDateTime fim = LocalDateTime.now();

        verify(tokenRepository).save(captor.capture());

        EmailVerificationToken token = captor.getValue();

        assertTrue(link.startsWith(
                "https://finantrack.test/confirm?token="
        ));
        assertEquals(64, token.getTokenHash().length());
        assertEquals(user, token.getUser());

        assertFalse(token.isUsed());
        assertTrue(
                !token.getExpiresAt().isBefore(inicio.plusHours(24))
                        && !token.getExpiresAt().isAfter(fim.plusHours(24))
        );
    }

    @Test
    void deveCriarLinkComSeparadorEQuandoUrlJaPossuirParametros() {
        ReflectionTestUtils.setField(
                service,
                "frontendUrl",
                "https://finantrack.test/confirm?source=signup"
        );

        String link = service.createVerificationLink(user);

        assertTrue(link.startsWith(
                "https://finantrack.test/confirm?source=signup&token="
        ));
    }

    @Test
    void deveLancarErroQuandoBrevoNaoEstiverConfiguradoEmProducao() {
        ReflectionTestUtils.setField(
                service, "showVerificationLink", false
        );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.createVerificationLink(user)
        );

        assertEquals(
                "A variável BREVO_API_KEY não está configurada.",
                exception.getMessage()
        );

        verify(tokenRepository).save(any(EmailVerificationToken.class));
    }

    @Test
    void deveLancarErroQuandoEmailDoRemetenteNaoEstiverConfigurado() {
        ReflectionTestUtils.setField(
                service, "brevoApiKey", "chave-teste"
        );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.createVerificationLink(user)
        );

        assertEquals(
                "A variável BREVO_SENDER_EMAIL não está configurada.",
                exception.getMessage()
        );
    }

    @Test
    void deveEnviarEmailPelaBrevoComSucesso() {
        ReflectionTestUtils.setField(
                service, "showVerificationLink", false
        );
        ReflectionTestUtils.setField(
                service, "brevoApiKey", "chave-teste"
        );
        ReflectionTestUtils.setField(
                service, "senderEmail", "contato@finantrack.com"
        );

        server.expect(requestTo(
                        "https://api.brevo.com/v3/smtp/email"
                ))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "chave-teste"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "Confirme seu e-mail - FinanTrack"
                        )
                ))
                .andRespond(withSuccess(
                        "{}",
                        MediaType.APPLICATION_JSON
                ));

        String link = service.createVerificationLink(user);

        assertTrue(link.contains("token="));

        server.verify();
    }

    @Test
    void deveEscaparCaracteresEspeciaisNoHtmlDoEmail() {
        user.setName("<script>Teste & \"Nome\"</script>");

        ReflectionTestUtils.setField(
                service, "showVerificationLink", false
        );
        ReflectionTestUtils.setField(
                service, "brevoApiKey", "chave-teste"
        );
        ReflectionTestUtils.setField(
                service, "senderEmail", "contato@finantrack.com"
        );

        server.expect(requestTo(
                        "https://api.brevo.com/v3/smtp/email"
                ))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "&lt;script&gt;"
                        )
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "&amp;"
                        )
                ))
                .andRespond(withSuccess(
                        "{}",
                        MediaType.APPLICATION_JSON
                ));

        assertDoesNotThrow(
                () -> service.createVerificationLink(user)
        );

        server.verify();
    }

    @Test
    void deveReenviarLinkParaUsuarioNaoVerificado() {
        doNothing().when(tokenRepository)
                .deleteByUserId(user.getId());

        assertDoesNotThrow(
                () -> service.resendVerificationLink(user)
        );

        verify(tokenRepository).deleteByUserId(user.getId());
        verify(tokenRepository).save(any(EmailVerificationToken.class));
    }

    @Test
    void naoDeveReenviarLinkParaUsuarioJaVerificado() {
        user.setEmailVerified(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.resendVerificationLink(user)
        );

        assertEquals(
                "Este e-mail já está confirmado.",
                exception.getMessage()
        );

        verifyNoInteractions(tokenRepository);
    }

    @Test
    void naoDeveVerificarTokenNulo() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.verifyEmail(null)
        );

        assertEquals(
                "Token de confirmação inválido.",
                exception.getMessage()
        );

        verifyNoInteractions(tokenRepository);
    }

    @Test
    void naoDeveVerificarTokenVazio() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.verifyEmail("   ")
        );

        assertEquals(
                "Token de confirmação inválido.",
                exception.getMessage()
        );

        verifyNoInteractions(tokenRepository);
    }

    @Test
    void naoDeveVerificarTokenInexistente() {
        String rawToken = "token-inexistente";

        when(tokenRepository.findByTokenHash(hashToken(rawToken)))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.verifyEmail(rawToken)
        );

        assertEquals(
                "Link de confirmação inválido ou inexistente.",
                exception.getMessage()
        );
    }

    @Test
    void naoDeveVerificarTokenJaUtilizado() {
        String rawToken = "token-utilizado";

        EmailVerificationToken token = criarToken(
                rawToken,
                LocalDateTime.now().plusHours(1)
        );

        token.setUsedAt(LocalDateTime.now().minusMinutes(5));

        when(tokenRepository.findByTokenHash(hashToken(rawToken)))
                .thenReturn(Optional.of(token));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.verifyEmail(rawToken)
        );

        assertEquals(
                "Este link de confirmação já foi utilizado.",
                exception.getMessage()
        );

        assertFalse(Boolean.TRUE.equals(user.getEmailVerified()));
    }

    @Test
    void naoDeveVerificarTokenExpirado() {
        String rawToken = "token-expirado";

        EmailVerificationToken token = criarToken(
                rawToken,
                LocalDateTime.now().minusHours(1)
        );

        when(tokenRepository.findByTokenHash(hashToken(rawToken)))
                .thenReturn(Optional.of(token));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.verifyEmail(rawToken)
        );

        assertEquals(
                "Este link de confirmação expirou. Solicite um novo.",
                exception.getMessage()
        );

        assertFalse(Boolean.TRUE.equals(user.getEmailVerified()));
    }

    @Test
    void deveConfirmarEmailComTokenValido() {
        String rawToken = "token-valido";

        EmailVerificationToken token = criarToken(
                rawToken,
                LocalDateTime.now().plusHours(1)
        );

        when(tokenRepository.findByTokenHash(hashToken(rawToken)))
                .thenReturn(Optional.of(token));

        service.verifyEmail(rawToken);

        assertTrue(user.getEmailVerified());
        assertNotNull(token.getUsedAt());
        assertTrue(token.isUsed());
    }

    private EmailVerificationToken criarToken(
            String rawToken,
            LocalDateTime expiresAt
    ) {
        return new EmailVerificationToken(
                hashToken(rawToken),
                user,
                expiresAt
        );
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(StandardCharsets.UTF_8)
            );

            StringBuilder hex = new StringBuilder();

            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }

            return hex.toString();

        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
