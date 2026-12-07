
package com.gestaofinanceira.modules.consultation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsultationControllerTest {

    private ConsultationService consultationService;
    private ConsultationController controller;

    @BeforeEach
    void setUp() {
        consultationService = mock(ConsultationService.class);
        controller = new ConsultationController(consultationService);
    }

    @Test
    void deveEnviarSolicitacaoComSucesso() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                "teste@email.com",
                "21999999999",
                "Gostaria de conhecer os serviços."
        );

        ResponseEntity<Map<String, String>> response =
                controller.sendConsultation(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertEquals(
                "Solicitação enviada com sucesso! Entraremos em contato em breve.",
                response.getBody().get("message")
        );

        verify(consultationService).sendConsultation(request);
    }

    @Test
    void devePropagarErroQuandoServicoFalhar() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                "teste@email.com",
                "21999999999",
                "Mensagem de teste."
        );

        doThrow(new IllegalStateException("Falha no envio"))
                .when(consultationService)
                .sendConsultation(request);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> controller.sendConsultation(request)
        );

        assertEquals("Falha no envio", exception.getMessage());
    }
}
