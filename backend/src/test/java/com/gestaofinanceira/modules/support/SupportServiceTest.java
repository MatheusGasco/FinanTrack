
package com.gestaofinanceira.modules.support;

import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.modules.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SupportServiceTest {

    private RestClient.Builder restClientBuilder;
    private RestClient restClient;
    private RestClient.RequestBodyUriSpec requestBodyUriSpec;
    private RestClient.RequestBodySpec requestBodySpec;
    private RestClient.ResponseSpec responseSpec;
    private UserRepository userRepository;
    private SupportService supportService;

    @BeforeEach
    void setUp() {
        restClientBuilder = mock(RestClient.Builder.class);
        restClient = mock(RestClient.class);
        requestBodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        requestBodySpec = mock(RestClient.RequestBodySpec.class);
        responseSpec = mock(RestClient.ResponseSpec.class);
        userRepository = mock(UserRepository.class);

        when(restClientBuilder.build()).thenReturn(restClient);
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), any(String[].class)))
                .thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(any(MediaType.class)))
                .thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class)))
                .thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity())
                .thenReturn(ResponseEntity.<Void>ok().build());

        supportService = new SupportService(
                restClientBuilder,
                userRepository
        );

        ReflectionTestUtils.setField(
                supportService, "brevoApiKey", "chave-teste"
        );
        ReflectionTestUtils.setField(
                supportService, "senderEmail", "remetente@example.com"
        );
        ReflectionTestUtils.setField(
                supportService, "senderName", "FinanTrack"
        );
    }

    private SupportRequest criarSolicitacao() {
        return new SupportRequest(
                "SUGESTAO",
                "Matheus",
                "matheus@example.com",
                "Teste",
                "Mensagem de teste"
        );
    }

    @Test
    void deveLancarExcecaoQuandoServicoNaoEstiverConfigurado() {
        ReflectionTestUtils.setField(
                supportService, "brevoApiKey", ""
        );

        assertThrows(
                IllegalStateException.class,
                () -> supportService.sendSupport(criarSolicitacao(), null)
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(restClient);
    }

    @Test
    void deveLancarExcecaoQuandoRemetenteNaoEstiverConfigurado() {
        ReflectionTestUtils.setField(
                supportService, "senderEmail", " "
        );

        assertThrows(
                IllegalStateException.class,
                () -> supportService.sendSupport(criarSolicitacao(), null)
        );

        verifyNoInteractions(restClient);
    }

    @Test
    void deveLancarExcecaoQuandoUsuarioAutenticadoNaoForEncontrado() {
        when(userRepository.findByEmail("matheus@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> supportService.sendSupport(
                        criarSolicitacao(),
                        "matheus@example.com"
                )
        );

        verify(userRepository).findByEmail("matheus@example.com");
        verifyNoInteractions(restClient);
    }

    @Test
    void deveLancarExcecaoQuandoVisitanteNaoInformarNome() {
        SupportRequest request = new SupportRequest(
                "SUGESTAO",
                " ",
                "matheus@example.com",
                "Teste",
                "Mensagem"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> supportService.sendSupport(request, null)
        );

        verifyNoInteractions(restClient);
    }

    @Test
    void deveLancarExcecaoQuandoVisitanteNaoInformarEmail() {
        SupportRequest request = new SupportRequest(
                "SUGESTAO",
                "Matheus",
                " ",
                "Teste",
                "Mensagem"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> supportService.sendSupport(request, null)
        );

        verifyNoInteractions(restClient);
    }

    @Test
    void deveEnviarMensagemComoVisitante() {
        supportService.sendSupport(criarSolicitacao(), null);

        verify(restClient).post();
        verify(requestBodySpec).retrieve();
        verify(responseSpec).toBodilessEntity();
        verifyNoInteractions(userRepository);
    }

    @Test
    void deveEnviarMensagemComoUsuarioAutenticado() {
        User user = User.builder()
                .name("Matheus")
                .email("matheus@example.com")
                .password("senha")
                .build();

        when(userRepository.findByEmail("matheus@example.com"))
                .thenReturn(Optional.of(user));

        supportService.sendSupport(
                criarSolicitacao(),
                "matheus@example.com"
        );

        verify(userRepository).findByEmail("matheus@example.com");
        verify(restClient).post();
        verify(responseSpec).toBodilessEntity();
    }

    @Test
    void deveEscaparConteudoHtmlAntesDeEnviar() {
        SupportRequest request = new SupportRequest(
                "SUGESTAO",
                "Matheus",
                "matheus@example.com",
                "<script>alert(\"teste\")</script>",
                "<b>Mensagem</b> & teste"
        );

        supportService.sendSupport(request, null);

        org.mockito.ArgumentCaptor<Object> captor =
                org.mockito.ArgumentCaptor.forClass(Object.class);

        verify(requestBodySpec).body(captor.capture());

        Map<?, ?> payload = (Map<?, ?>) captor.getValue();

        String html = (String) payload.get("htmlContent");

        assertTrue(html.contains("&lt;script&gt;"));
        assertTrue(html.contains("&lt;b&gt;"));
        assertTrue(html.contains("&amp;"));
        assertFalse(html.contains("<script>"));
    }

    @Test
    void deveConverterFalhaNoEnvioEmExcecaoDeNegocio() {
        when(responseSpec.toBodilessEntity())
                .thenThrow(new RuntimeException("Falha simulada"));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> supportService.sendSupport(criarSolicitacao(), null)
        );

        assertEquals(
                "Não foi possível enviar sua mensagem. Tente novamente.",
                exception.getMessage()
        );
    }
}
