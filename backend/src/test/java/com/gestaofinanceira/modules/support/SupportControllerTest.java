
package com.gestaofinanceira.modules.support;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class SupportControllerTest {

    @Test
    void deveEnviarSolicitacaoDeSuporteComSucesso() {

        SupportService supportService = mock(SupportService.class);

        SupportController controller =
                new SupportController(supportService);

        SupportRequest supportRequest = new SupportRequest(
                "SUGESTAO",
                "Teste",
                "teste@example.com",
                "Teste de suporte",
                "Mensagem de teste"
        );

        var response = controller.sendSupport(
                supportRequest,
                null
        );

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        verify(supportService, times(1))
                .sendSupport(supportRequest, null);
    }
}
