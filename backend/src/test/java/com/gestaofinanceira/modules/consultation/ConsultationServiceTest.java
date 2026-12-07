
package com.gestaofinanceira.modules.consultation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ConsultationServiceTest {

    private ConsultationService service;
    private MockRestServiceServer server;

    private ConsultationRequest request;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();

        service = new ConsultationService(builder);

        ReflectionTestUtils.setField(
                service, "brevoApiKey", "chave-teste"
        );
        ReflectionTestUtils.setField(
                service, "senderEmail", "contato@finantrack.com"
        );
        ReflectionTestUtils.setField(
                service, "senderName", "FinanTrack"
        );

        request = new ConsultationRequest(
                "Usuario Teste",
                "teste@email.com",
                "21999999999",
                "Gostaria de conhecer os serviços de consultoria."
        );
    }

    @Test
    void naoDeveEnviarQuandoChaveBrevoNaoEstiverConfigurada() {
        ReflectionTestUtils.setField(service, "brevoApiKey", "");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.sendConsultation(request)
        );

        assertEquals(
                "Serviço de e-mail não configurado.",
                exception.getMessage()
        );

        server.verify();
    }

    @Test
    void naoDeveEnviarQuandoRemetenteNaoEstiverConfigurado() {
        ReflectionTestUtils.setField(service, "senderEmail", " ");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.sendConsultation(request)
        );

        assertEquals(
                "Remetente de e-mail não configurado.",
                exception.getMessage()
        );

        server.verify();
    }

    @Test
    void deveEnviarSolicitacaoPelaBrevoComSucesso() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "chave-teste"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "Solicitação de consultoria financeira"
                        )
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "teste@email.com"
                        )
                ))
                .andRespond(withSuccess());

        assertDoesNotThrow(
                () -> service.sendConsultation(request)
        );

        server.verify();
    }

    @Test
    void deveEscaparCaracteresEspeciaisNoHtml() {
        ConsultationRequest requestMaliciosa =
                new ConsultationRequest(
                        "<script>Nome & Teste</script>",
                        "teste@email.com",
                        "<b>21999999999</b>",
                        "<img src=x onerror=\"alert('xss')\"> & mensagem"
                );

        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "&lt;script&gt;Nome &amp; Teste&lt;/script&gt;"
                        )
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "&lt;b&gt;21999999999&lt;/b&gt;"
                        )
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "&lt;img src=x onerror=&quot;alert(&#39;xss&#39;)&quot;&gt; &amp; mensagem"
                        )
                ))
                .andRespond(withSuccess());

        service.sendConsultation(requestMaliciosa);

        server.verify();
    }

    @Test
    void deveConverterQuebrasDeLinhaDaMensagemParaHtml() {
        ConsultationRequest requestComQuebras =
                new ConsultationRequest(
                        "Usuario Teste",
                        "teste@email.com",
                        "21999999999",
                        "Primeira linha\nSegunda linha"
                );

        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "Primeira linha<br>Segunda linha"
                        )
                ))
                .andRespond(withSuccess());

        service.sendConsultation(requestComQuebras);

        server.verify();
    }

    @Test
    void deveConverterFalhaDaBrevoEmIllegalStateException() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andRespond(withServerError());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.sendConsultation(request)
        );

        assertEquals(
                "Não foi possível enviar sua solicitação. Tente novamente.",
                exception.getMessage()
        );

        server.verify();
    }
}
