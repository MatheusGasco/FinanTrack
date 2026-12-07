
package com.gestaofinanceira.modules.investment;

import com.gestaofinanceira.modules.account.Account;
import com.gestaofinanceira.modules.asset.Asset;
import com.gestaofinanceira.modules.user.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InvestmentTransactionTest {

    @Test
    void deveCriarTransacaoPeloConstrutorCompleto() {
        UUID id = UUID.randomUUID();
        User user = new User();
        Account account = new Account();
        Asset asset = new Asset();
        LocalDate date = LocalDate.now();
        LocalDateTime createdAt = LocalDateTime.now();

        InvestmentTransaction transaction = new InvestmentTransaction(
                id, user, account, asset,
                InvestmentTransactionType.BUY,
                new BigDecimal("10"),
                new BigDecimal("25.50"),
                new BigDecimal("2.00"),
                new BigDecimal("257.00"),
                date, createdAt
        );

        assertEquals(id, transaction.getId());
        assertSame(user, transaction.getUser());
        assertSame(account, transaction.getAccount());
        assertSame(asset, transaction.getAsset());
        assertEquals(InvestmentTransactionType.BUY, transaction.getType());
        assertEquals(new BigDecimal("10"), transaction.getQuantity());
        assertEquals(new BigDecimal("25.50"), transaction.getUnitPrice());
        assertEquals(new BigDecimal("2.00"), transaction.getFees());
        assertEquals(new BigDecimal("257.00"), transaction.getTotalAmount());
        assertEquals(date, transaction.getTransactionDate());
        assertEquals(createdAt, transaction.getCreatedAt());
    }

    @Test
    void deveUsarTaxasZeroQuandoConstrutorReceberNull() {
        InvestmentTransaction transaction = new InvestmentTransaction(
                UUID.randomUUID(),
                new User(),
                new Account(),
                new Asset(),
                InvestmentTransactionType.BUY,
                BigDecimal.ONE,
                BigDecimal.TEN,
                null,
                BigDecimal.TEN,
                LocalDate.now(),
                LocalDateTime.now()
        );

        assertEquals(BigDecimal.ZERO, transaction.getFees());
    }

    @Test
    void deveCriarTransacaoPeloConstrutorSemConta() {
        InvestmentTransaction transaction = new InvestmentTransaction(
                UUID.randomUUID(),
                new User(),
                new Asset(),
                InvestmentTransactionType.SELL,
                new BigDecimal("5"),
                new BigDecimal("30"),
                new BigDecimal("1.50"),
                new BigDecimal("148.50"),
                LocalDate.now(),
                LocalDateTime.now()
        );

        assertNull(transaction.getAccount());
        assertEquals(InvestmentTransactionType.SELL, transaction.getType());
        assertEquals(new BigDecimal("1.50"), transaction.getFees());
    }

    @Test
    void deveCriarTransacaoPeloBuilder() {
        UUID id = UUID.randomUUID();
        User user = new User();
        Account account = new Account();
        Asset asset = new Asset();
        LocalDate date = LocalDate.now();
        LocalDateTime createdAt = LocalDateTime.now();

        InvestmentTransaction transaction = InvestmentTransaction.builder()
                .id(id)
                .user(user)
                .account(account)
                .asset(asset)
                .type(InvestmentTransactionType.BUY)
                .quantity(new BigDecimal("3"))
                .unitPrice(new BigDecimal("100"))
                .fees(new BigDecimal("5"))
                .totalAmount(new BigDecimal("305"))
                .transactionDate(date)
                .createdAt(createdAt)
                .build();

        assertEquals(id, transaction.getId());
        assertSame(user, transaction.getUser());
        assertSame(account, transaction.getAccount());
        assertSame(asset, transaction.getAsset());
        assertEquals(InvestmentTransactionType.BUY, transaction.getType());
        assertEquals(new BigDecimal("3"), transaction.getQuantity());
        assertEquals(new BigDecimal("100"), transaction.getUnitPrice());
        assertEquals(new BigDecimal("5"), transaction.getFees());
        assertEquals(new BigDecimal("305"), transaction.getTotalAmount());
        assertEquals(date, transaction.getTransactionDate());
        assertEquals(createdAt, transaction.getCreatedAt());
    }

    @Test
    void deveUsarTaxasZeroComoPadraoNoBuilder() {
        InvestmentTransaction transaction = InvestmentTransaction.builder()
                .build();

        assertEquals(BigDecimal.ZERO, transaction.getFees());
    }

    @Test
    void deveExecutarTodosOsGettersESetters() {
        InvestmentTransaction transaction = new InvestmentTransaction();

        UUID id = UUID.randomUUID();
        User user = new User();
        Account account = new Account();
        Asset asset = new Asset();
        LocalDate date = LocalDate.now();
        LocalDateTime createdAt = LocalDateTime.now();

        transaction.setId(id);
        transaction.setUser(user);
        transaction.setAccount(account);
        transaction.setAsset(asset);
        transaction.setType(InvestmentTransactionType.SELL);
        transaction.setQuantity(new BigDecimal("8"));
        transaction.setUnitPrice(new BigDecimal("50"));
        transaction.setFees(new BigDecimal("3"));
        transaction.setTotalAmount(new BigDecimal("397"));
        transaction.setTransactionDate(date);
        transaction.setCreatedAt(createdAt);

        assertEquals(id, transaction.getId());
        assertSame(user, transaction.getUser());
        assertSame(account, transaction.getAccount());
        assertSame(asset, transaction.getAsset());
        assertEquals(InvestmentTransactionType.SELL, transaction.getType());
        assertEquals(new BigDecimal("8"), transaction.getQuantity());
        assertEquals(new BigDecimal("50"), transaction.getUnitPrice());
        assertEquals(new BigDecimal("3"), transaction.getFees());
        assertEquals(new BigDecimal("397"), transaction.getTotalAmount());
        assertEquals(date, transaction.getTransactionDate());
        assertEquals(createdAt, transaction.getCreatedAt());
    }

    @Test
    void devePermitirDefinirTaxasNulasPeloSetter() {
        InvestmentTransaction transaction = new InvestmentTransaction();

        transaction.setFees(null);

        assertNull(transaction.getFees());
    }
}
