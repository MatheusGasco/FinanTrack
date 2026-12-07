
package com.gestaofinanceira.modules.account;

import com.gestaofinanceira.modules.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountControllerTest {

    private AccountService accountService;
    private AccountController accountController;

    private User user;
    private UUID accountId;
    private AccountDTO.Request request;
    private AccountDTO.Response response;

    @BeforeEach
    void setUp() {
        accountService = mock(AccountService.class);
        accountController = new AccountController(accountService);

        user = User.builder()
                .id(UUID.randomUUID())
                .name("Matheus")
                .email("matheus@example.com")
                .password("senha")
                .build();

        accountId = UUID.randomUUID();

        request = new AccountDTO.Request(
                "Conta principal",
                AccountType.CHECKING,
                new BigDecimal("1500.00"),
                "BRL",
                "#123456"
        );

        response = new AccountDTO.Response(
                accountId,
                "Conta principal",
                AccountType.CHECKING,
                new BigDecimal("1500.00"),
                "BRL",
                "#123456",
                null
        );
    }

    @Test
    void deveListarContasDoUsuario() {
        when(accountService.listByUser(user))
                .thenReturn(List.of(response));

        ResponseEntity<List<AccountDTO.Response>> result =
                accountController.list(user);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNotNull(result.getBody());
        assertEquals(1, result.getBody().size());
        assertEquals(accountId, result.getBody().get(0).getId());

        verify(accountService).listByUser(user);
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoExistiremContas() {
        when(accountService.listByUser(user))
                .thenReturn(List.of());

        ResponseEntity<List<AccountDTO.Response>> result =
                accountController.list(user);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNotNull(result.getBody());
        assertTrue(result.getBody().isEmpty());

        verify(accountService).listByUser(user);
    }

    @Test
    void deveCriarContaERetornarStatusCreated() {
        when(accountService.create(request, user))
                .thenReturn(response);

        ResponseEntity<AccountDTO.Response> result =
                accountController.create(request, user);

        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertNotNull(result.getBody());
        assertEquals(accountId, result.getBody().getId());

        verify(accountService).create(request, user);
    }

    @Test
    void deveAtualizarContaERetornarStatusOk() {
        when(accountService.update(accountId, request, user))
                .thenReturn(response);

        ResponseEntity<AccountDTO.Response> result =
                accountController.update(accountId, request, user);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNotNull(result.getBody());
        assertEquals("Conta principal", result.getBody().getName());

        verify(accountService).update(accountId, request, user);
    }

    @Test
    void deveExcluirContaERetornarNoContent() {
        doNothing().when(accountService).delete(accountId, user);

        ResponseEntity<Void> result =
                accountController.delete(accountId, user);

        assertEquals(HttpStatus.NO_CONTENT, result.getStatusCode());
        assertNull(result.getBody());

        verify(accountService).delete(accountId, user);
    }
}
