
package com.gestaofinanceira.modules.transaction;

import com.gestaofinanceira.modules.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransactionControllerTest {

    private TransactionService transactionService;
    private TransactionController controller;

    @BeforeEach
    void setUp() {
        transactionService = mock(TransactionService.class);
        controller = new TransactionController(transactionService);
    }

    @Test
    void deveListarTransacoesSemFiltros() {
        User user = mock(User.class);
        TransactionDTO.Response response = mock(TransactionDTO.Response.class);

        when(transactionService.listFiltered(user, null, null, null, null))
                .thenReturn(List.of(response));

        var result = controller.list(user, null, null, null, null);

        assertEquals(200, result.getStatusCode().value());
        assertEquals(1, result.getBody().size());
        verify(transactionService).listFiltered(user, null, null, null, null);
    }

    @Test
    void deveListarTransacoesComFiltros() {
        User user = mock(User.class);
        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2026, 12, 31);
        TransactionType type = TransactionType.EXPENSE;
        UUID accountId = UUID.randomUUID();

        when(transactionService.listFiltered(
                user, startDate, endDate, type, accountId
        )).thenReturn(List.of());

        var result = controller.list(
                user, startDate, endDate, type, accountId
        );

        assertEquals(200, result.getStatusCode().value());
        assertNotNull(result.getBody());

        verify(transactionService).listFiltered(
                user, startDate, endDate, type, accountId
        );
    }

    @Test
    void deveCriarTransacaoERetornarCreated() {
        User user = mock(User.class);
        TransactionDTO.Request request = mock(TransactionDTO.Request.class);
        TransactionDTO.Response response = mock(TransactionDTO.Response.class);

        when(transactionService.create(request, user)).thenReturn(response);

        var result = controller.create(request, user);

        assertEquals(201, result.getStatusCode().value());
        assertSame(response, result.getBody());

        verify(transactionService).create(request, user);
    }

    @Test
    void deveAtualizarTransacaoERetornarOk() {
        UUID id = UUID.randomUUID();
        User user = mock(User.class);
        TransactionDTO.Request request = mock(TransactionDTO.Request.class);
        TransactionDTO.Response response = mock(TransactionDTO.Response.class);

        when(transactionService.update(id, request, user)).thenReturn(response);

        var result = controller.update(id, request, user);

        assertEquals(200, result.getStatusCode().value());
        assertSame(response, result.getBody());

        verify(transactionService).update(id, request, user);
    }

    @Test
    void deveExcluirTransacaoERetornarNoContent() {
        UUID id = UUID.randomUUID();
        User user = mock(User.class);

        var result = controller.delete(id, user);

        assertEquals(204, result.getStatusCode().value());
        assertNull(result.getBody());

        verify(transactionService).delete(id, user);
    }
}
