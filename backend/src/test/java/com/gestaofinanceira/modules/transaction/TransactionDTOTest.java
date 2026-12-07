
package com.gestaofinanceira.modules.transaction;

import com.gestaofinanceira.modules.account.Account;
import com.gestaofinanceira.modules.account.AccountDTO;
import com.gestaofinanceira.modules.account.AccountType;
import com.gestaofinanceira.modules.category.Category;
import com.gestaofinanceira.modules.category.CategoryDTO;
import com.gestaofinanceira.modules.category.CategoryType;
import com.gestaofinanceira.modules.user.User;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class TransactionDTOTest {

    private static Validator validator;

    @BeforeAll
    static void configurarValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void deveTestarRequestComConstrutorEGetters() {
        UUID accountId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID destinationId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 11, 25);
        BigDecimal amount = new BigDecimal("150.00");

        TransactionDTO.Request request = new TransactionDTO.Request(
                accountId, categoryId, destinationId,
                TransactionType.EXPENSE, amount, date,
                "Conta de luz", true
        );

        assertEquals(accountId, request.getAccountId());
        assertEquals(categoryId, request.getCategoryId());
        assertEquals(destinationId, request.getDestinationAccountId());
        assertEquals(TransactionType.EXPENSE, request.getType());
        assertEquals(amount, request.getAmount());
        assertEquals(date, request.getTransactionDate());
        assertEquals("Conta de luz", request.getDescription());
        assertEquals(true, request.getIsPaid());
    }

    @Test
    void deveTestarRequestComConstrutorVazioESetters() {
        TransactionDTO.Request request = new TransactionDTO.Request();

        UUID accountId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID destinationId = UUID.randomUUID();
        LocalDate date = LocalDate.now();
        BigDecimal amount = new BigDecimal("200.00");

        request.setAccountId(accountId);
        request.setCategoryId(categoryId);
        request.setDestinationAccountId(destinationId);
        request.setType(TransactionType.INCOME);
        request.setAmount(amount);
        request.setTransactionDate(date);
        request.setDescription("Salário");
        request.setIsPaid(false);

        assertEquals(accountId, request.getAccountId());
        assertEquals(categoryId, request.getCategoryId());
        assertEquals(destinationId, request.getDestinationAccountId());
        assertEquals(TransactionType.INCOME, request.getType());
        assertEquals(amount, request.getAmount());
        assertEquals(date, request.getTransactionDate());
        assertEquals("Salário", request.getDescription());
        assertEquals(false, request.getIsPaid());
    }

    @Test
    void deveValidarRequestCorreto() {
        TransactionDTO.Request request = new TransactionDTO.Request(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                TransactionType.EXPENSE,
                new BigDecimal("100.00"),
                LocalDate.now(),
                "Pagamento",
                true
        );

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void deveIdentificarCamposObrigatoriosAusentesNoRequest() {
        TransactionDTO.Request request = new TransactionDTO.Request();

        var violations = validator.validate(request);

        assertEquals(5, violations.size());
    }

    @Test
    void deveRejeitarValorZeroNoRequest() {
        TransactionDTO.Request request = new TransactionDTO.Request(
                UUID.randomUUID(),
                null,
                null,
                TransactionType.EXPENSE,
                BigDecimal.ZERO,
                LocalDate.now(),
                "Teste",
                true
        );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void deveTestarResponseComConstrutorEGetters() {
        UUID id = UUID.randomUUID();
        AccountDTO.Response account = new AccountDTO.Response();
        CategoryDTO.Response category = new CategoryDTO.Response();
        AccountDTO.Response destination = new AccountDTO.Response();
        LocalDate date = LocalDate.of(2026, 11, 25);
        LocalDateTime createdAt = LocalDateTime.now();
        BigDecimal amount = new BigDecimal("350.00");

        TransactionDTO.Response response = new TransactionDTO.Response(
                id, account, category, destination,
                TransactionType.TRANSFER, amount, date,
                "Transferência", false, createdAt
        );

        assertEquals(id, response.getId());
        assertSame(account, response.getAccount());
        assertSame(category, response.getCategory());
        assertSame(destination, response.getDestinationAccount());
        assertEquals(TransactionType.TRANSFER, response.getType());
        assertEquals(amount, response.getAmount());
        assertEquals(date, response.getTransactionDate());
        assertEquals("Transferência", response.getDescription());
        assertFalse(response.isPaid());
        assertEquals(createdAt, response.getCreatedAt());
    }

    @Test
    void deveTestarResponseComConstrutorVazioESetters() {
        TransactionDTO.Response response = new TransactionDTO.Response();

        UUID id = UUID.randomUUID();
        AccountDTO.Response account = new AccountDTO.Response();
        CategoryDTO.Response category = new CategoryDTO.Response();
        AccountDTO.Response destination = new AccountDTO.Response();
        LocalDate date = LocalDate.now();
        LocalDateTime createdAt = LocalDateTime.now();
        BigDecimal amount = new BigDecimal("500.00");

        response.setId(id);
        response.setAccount(account);
        response.setCategory(category);
        response.setDestinationAccount(destination);
        response.setType(TransactionType.INCOME);
        response.setAmount(amount);
        response.setTransactionDate(date);
        response.setDescription("Recebimento");
        response.setPaid(true);
        response.setCreatedAt(createdAt);

        assertEquals(id, response.getId());
        assertSame(account, response.getAccount());
        assertSame(category, response.getCategory());
        assertSame(destination, response.getDestinationAccount());
        assertEquals(TransactionType.INCOME, response.getType());
        assertEquals(amount, response.getAmount());
        assertEquals(date, response.getTransactionDate());
        assertEquals("Recebimento", response.getDescription());
        assertTrue(response.isPaid());
        assertEquals(createdAt, response.getCreatedAt());
    }

    @Test
    void deveConverterTransacaoComCategoriaEContaDestino() {
        UUID id = UUID.randomUUID();

        Account account = criarConta("Conta principal");
        Account destination = criarConta("Conta destino");

        Category category = Category.builder()
                .id(UUID.randomUUID())
                .name("Alimentação")
                .type(CategoryType.EXPENSE)
                .icon("utensils")
                .color("#FF0000")
                .isDefault(false)
                .build();

        LocalDate date = LocalDate.of(2026, 11, 20);
        LocalDateTime createdAt = LocalDateTime.of(2026, 11, 20, 10, 30);

        Transaction transaction = Transaction.builder()
                .id(id)
                .user(mock(User.class))
                .account(account)
                .category(category)
                .destinationAccount(destination)
                .type(TransactionType.TRANSFER)
                .amount(new BigDecimal("250.00"))
                .transactionDate(date)
                .description("Transferência")
                .isPaid(true)
                .createdAt(createdAt)
                .build();

        TransactionDTO.Response response =
                TransactionDTO.Response.fromEntity(transaction);

        assertEquals(id, response.getId());
        assertEquals("Conta principal", response.getAccount().getName());
        assertEquals("Alimentação", response.getCategory().getName());
        assertEquals("Conta destino", response.getDestinationAccount().getName());
        assertEquals(TransactionType.TRANSFER, response.getType());
        assertEquals(new BigDecimal("250.00"), response.getAmount());
        assertEquals(date, response.getTransactionDate());
        assertEquals("Transferência", response.getDescription());
        assertTrue(response.isPaid());
        assertEquals(createdAt, response.getCreatedAt());
    }

    @Test
    void deveConverterTransacaoSemCategoriaEContaDestino() {
        Transaction transaction = Transaction.builder()
                .id(UUID.randomUUID())
                .user(mock(User.class))
                .account(criarConta("Conta corrente"))
                .category(null)
                .destinationAccount(null)
                .type(TransactionType.EXPENSE)
                .amount(new BigDecimal("75.00"))
                .transactionDate(LocalDate.now())
                .description("Despesa")
                .isPaid(false)
                .createdAt(LocalDateTime.now())
                .build();

        TransactionDTO.Response response =
                TransactionDTO.Response.fromEntity(transaction);

        assertNotNull(response.getAccount());
        assertEquals("Conta corrente", response.getAccount().getName());
        assertNull(response.getCategory());
        assertNull(response.getDestinationAccount());
        assertFalse(response.isPaid());
    }

    private Account criarConta(String name) {
        return Account.builder()
                .id(UUID.randomUUID())
                .name(name)
                .type(AccountType.CHECKING)
                .balance(new BigDecimal("1000.00"))
                .currency("BRL")
                .color("#0000FF")
                .build();
    }
}
