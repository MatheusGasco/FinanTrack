
package com.gestaofinanceira.modules.transaction;

import com.gestaofinanceira.modules.account.Account;
import com.gestaofinanceira.modules.category.Category;
import com.gestaofinanceira.modules.user.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionTest {

    @Test
    void deveCriarTransactionComConstrutorCompleto() {
        UUID id = UUID.randomUUID();
        User user = new User();
        Account account = new Account();
        Category category = new Category();
        Account destinationAccount = new Account();
        LocalDate date = LocalDate.now();
        LocalDateTime createdAt = LocalDateTime.now();

        Transaction transaction = new Transaction(
                id, user, account, category, destinationAccount,
                TransactionType.EXPENSE,
                new BigDecimal("150.00"),
                date,
                "Compra",
                false,
                createdAt
        );

        assertEquals(id, transaction.getId());
        assertSame(user, transaction.getUser());
        assertSame(account, transaction.getAccount());
        assertSame(category, transaction.getCategory());
        assertSame(destinationAccount, transaction.getDestinationAccount());
        assertEquals(TransactionType.EXPENSE, transaction.getType());
        assertEquals(new BigDecimal("150.00"), transaction.getAmount());
        assertEquals(date, transaction.getTransactionDate());
        assertEquals("Compra", transaction.getDescription());
        assertFalse(transaction.isPaid());
        assertEquals(createdAt, transaction.getCreatedAt());
    }

    @Test
    void deveCriarTransactionComBuilder() {
        UUID id = UUID.randomUUID();
        User user = new User();
        Account account = new Account();
        Category category = new Category();
        Account destinationAccount = new Account();
        LocalDate date = LocalDate.now();
        LocalDateTime createdAt = LocalDateTime.now();

        Transaction transaction = Transaction.builder()
                .id(id)
                .user(user)
                .account(account)
                .category(category)
                .destinationAccount(destinationAccount)
                .type(TransactionType.INCOME)
                .amount(new BigDecimal("250.00"))
                .transactionDate(date)
                .description("Salário")
                .isPaid(false)
                .createdAt(createdAt)
                .build();

        assertEquals(id, transaction.getId());
        assertSame(user, transaction.getUser());
        assertSame(account, transaction.getAccount());
        assertSame(category, transaction.getCategory());
        assertSame(destinationAccount, transaction.getDestinationAccount());
        assertEquals(TransactionType.INCOME, transaction.getType());
        assertEquals(new BigDecimal("250.00"), transaction.getAmount());
        assertEquals(date, transaction.getTransactionDate());
        assertEquals("Salário", transaction.getDescription());
        assertFalse(transaction.isPaid());
        assertEquals(createdAt, transaction.getCreatedAt());
    }

    @Test
    void deveUsarValorPadraoDePagoNoBuilder() {
        Transaction transaction = Transaction.builder().build();

        assertTrue(transaction.isPaid());
    }

    @Test
    void deveAtualizarTodosOsCamposPelosSetters() {
        Transaction transaction = new Transaction();

        UUID id = UUID.randomUUID();
        User user = new User();
        Account account = new Account();
        Category category = new Category();
        Account destinationAccount = new Account();
        LocalDate date = LocalDate.now();
        LocalDateTime createdAt = LocalDateTime.now();

        transaction.setId(id);
        transaction.setUser(user);
        transaction.setAccount(account);
        transaction.setCategory(category);
        transaction.setDestinationAccount(destinationAccount);
        transaction.setType(TransactionType.TRANSFER);
        transaction.setAmount(new BigDecimal("300.00"));
        transaction.setTransactionDate(date);
        transaction.setDescription("Transferência");
        transaction.setPaid(true);
        transaction.setCreatedAt(createdAt);

        assertEquals(id, transaction.getId());
        assertSame(user, transaction.getUser());
        assertSame(account, transaction.getAccount());
        assertSame(category, transaction.getCategory());
        assertSame(destinationAccount, transaction.getDestinationAccount());
        assertEquals(TransactionType.TRANSFER, transaction.getType());
        assertEquals(new BigDecimal("300.00"), transaction.getAmount());
        assertEquals(date, transaction.getTransactionDate());
        assertEquals("Transferência", transaction.getDescription());
        assertTrue(transaction.isPaid());
        assertEquals(createdAt, transaction.getCreatedAt());
    }
}
