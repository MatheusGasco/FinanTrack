
package com.gestaofinanceira.modules.account;

import com.gestaofinanceira.modules.user.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AccountDTOTest {

    @Test
    void deveCriarResponseComTodosOsCampos() {
        UUID id = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();

        AccountDTO.Response response = new AccountDTO.Response(
                id,
                "Conta principal",
                AccountType.CHECKING,
                new BigDecimal("1500.00"),
                "BRL",
                "#123456",
                createdAt
        );

        assertEquals(id, response.getId());
        assertEquals("Conta principal", response.getName());
        assertEquals(AccountType.CHECKING, response.getType());
        assertEquals(new BigDecimal("1500.00"), response.getBalance());
        assertEquals("BRL", response.getCurrency());
        assertEquals("#123456", response.getColor());
        assertEquals(createdAt, response.getCreatedAt());
    }

    @Test
    void deveConverterEntidadeParaResponse() {
        UUID id = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();

        User user = User.builder()
                .id(UUID.randomUUID())
                .name("Matheus")
                .email("matheus@example.com")
                .password("senha")
                .build();

        Account account = Account.builder()
                .id(id)
                .user(user)
                .name("Conta corrente")
                .type(AccountType.CHECKING)
                .balance(new BigDecimal("2500.00"))
                .currency("BRL")
                .color("#00FF00")
                .createdAt(createdAt)
                .build();

        AccountDTO.Response response =
                AccountDTO.Response.fromEntity(account);

        assertEquals(id, response.getId());
        assertEquals("Conta corrente", response.getName());
        assertEquals(AccountType.CHECKING, response.getType());
        assertEquals(new BigDecimal("2500.00"), response.getBalance());
        assertEquals("BRL", response.getCurrency());
        assertEquals("#00FF00", response.getColor());
        assertEquals(createdAt, response.getCreatedAt());
    }

    @Test
    void deveCriarResponseVazio() {
        AccountDTO.Response response = new AccountDTO.Response();

        assertNull(response.getId());
        assertNull(response.getName());
        assertNull(response.getType());
        assertNull(response.getBalance());
        assertNull(response.getCurrency());
        assertNull(response.getColor());
        assertNull(response.getCreatedAt());
    }

    @Test
    void deveAtualizarCamposDoResponsePelosSetters() {
        AccountDTO.Response response = new AccountDTO.Response();

        UUID id = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();

        response.setId(id);
        response.setName("Poupança");
        response.setType(AccountType.SAVINGS);
        response.setBalance(new BigDecimal("3000.00"));
        response.setCurrency("USD");
        response.setColor("#FF0000");
        response.setCreatedAt(createdAt);

        assertEquals(id, response.getId());
        assertEquals("Poupança", response.getName());
        assertEquals(AccountType.SAVINGS, response.getType());
        assertEquals(new BigDecimal("3000.00"), response.getBalance());
        assertEquals("USD", response.getCurrency());
        assertEquals("#FF0000", response.getColor());
        assertEquals(createdAt, response.getCreatedAt());
    }

    @Test
    void deveCriarRequestVazio() {
        AccountDTO.Request request = new AccountDTO.Request();

        assertNull(request.getName());
        assertNull(request.getType());
        assertNull(request.getInitialBalance());
        assertNull(request.getCurrency());
        assertNull(request.getColor());
    }

    @Test
    void deveCriarRequestComTodosOsCampos() {
        AccountDTO.Request request = new AccountDTO.Request(
                "Investimentos",
                AccountType.INVESTMENT,
                new BigDecimal("5000.00"),
                "BRL",
                "#123456"
        );

        assertEquals("Investimentos", request.getName());
        assertEquals(AccountType.INVESTMENT, request.getType());
        assertEquals(new BigDecimal("5000.00"), request.getInitialBalance());
        assertEquals("BRL", request.getCurrency());
        assertEquals("#123456", request.getColor());
    }

    @Test
    void deveAtualizarCamposDoRequestPelosSetters() {
        AccountDTO.Request request = new AccountDTO.Request();

        request.setName("Carteira");
        request.setType(AccountType.CASH);
        request.setInitialBalance(new BigDecimal("100.00"));
        request.setCurrency("BRL");
        request.setColor("#ABCDEF");

        assertEquals("Carteira", request.getName());
        assertEquals(AccountType.CASH, request.getType());
        assertEquals(new BigDecimal("100.00"), request.getInitialBalance());
        assertEquals("BRL", request.getCurrency());
        assertEquals("#ABCDEF", request.getColor());
    }
}
