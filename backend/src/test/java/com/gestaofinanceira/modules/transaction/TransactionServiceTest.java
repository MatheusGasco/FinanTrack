
package com.gestaofinanceira.modules.transaction;

import com.gestaofinanceira.modules.account.Account;
import com.gestaofinanceira.modules.account.AccountRepository;
import com.gestaofinanceira.modules.account.AccountService;
import com.gestaofinanceira.modules.account.AccountType;
import com.gestaofinanceira.modules.category.Category;
import com.gestaofinanceira.modules.category.CategoryRepository;
import com.gestaofinanceira.modules.category.CategoryType;
import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.shared.exception.BusinessException;
import com.gestaofinanceira.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private User user;

    private TransactionService transactionService;

    private Account account;
    private Account destinationAccount;

    private final UUID accountId = UUID.randomUUID();
    private final UUID destinationAccountId = UUID.randomUUID();
    private final UUID transactionId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(
                transactionRepository,
                accountService,
                accountRepository,
                categoryRepository
        );

        account = Account.builder()
                .id(accountId)
                .user(user)
                .name("Conta principal")
                .type(AccountType.CHECKING)
                .balance(new BigDecimal("1000.00"))
                .build();

        destinationAccount = Account.builder()
                .id(destinationAccountId)
                .user(user)
                .name("Conta secundária")
                .type(AccountType.SAVINGS)
                .balance(new BigDecimal("500.00"))
                .build();

        lenient().when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldListFilteredTransactions() {
        Transaction transaction = createTransaction(
                TransactionType.INCOME,
                account,
                null,
                new BigDecimal("100.00"),
                true
        );

        when(transactionRepository.findFiltered(
                user, null, null, null, null
        )).thenReturn(List.of(transaction));

        var result = transactionService.listFiltered(
                user, null, null, null, null
        );

        assertEquals(1, result.size());
        assertEquals(TransactionType.INCOME, result.get(0).getType());

        verify(transactionRepository).findFiltered(
                user, null, null, null, null
        );
    }

    @Test
    void shouldFindTransactionByIdAndUser() {
        Transaction transaction = createTransaction(
                TransactionType.INCOME,
                account,
                null,
                new BigDecimal("100.00"),
                true
        );

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        Transaction result = transactionService.findEntityByIdAndUser(
                transactionId, user
        );

        assertNotNull(result);
        assertEquals(TransactionType.INCOME, result.getType());
    }

    @Test
    void shouldThrowExceptionWhenTransactionDoesNotExist() {
        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> transactionService.findEntityByIdAndUser(
                        transactionId, user
                )
        );
    }

    @Test
    void shouldCreateIncomeAndIncreaseAccountBalance() {
        when(accountService.findActiveEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.INCOME,
                new BigDecimal("200.00"),
                true,
                null
        );

        TransactionDTO.Response result = transactionService.create(
                request, user
        );

        assertEquals(TransactionType.INCOME, result.getType());
        assertBalance("1200.00", account);

        verify(accountRepository).save(account);
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void shouldCreateExpenseAndDecreaseAccountBalance() {
        when(accountService.findActiveEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.EXPENSE,
                new BigDecimal("150.00"),
                true,
                null
        );

        transactionService.create(request, user);

        assertBalance("850.00", account);

        verify(accountRepository).save(account);
    }

    @Test
    void shouldCreateTransferAndUpdateBothBalances() {
        when(accountService.findActiveEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        when(accountService.findActiveEntityByIdAndUser(
                destinationAccountId, user
        )).thenReturn(destinationAccount);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.TRANSFER,
                new BigDecimal("300.00"),
                true,
                destinationAccountId
        );

        TransactionDTO.Response result = transactionService.create(
                request, user
        );

        assertEquals(TransactionType.TRANSFER, result.getType());
        assertBalance("700.00", account);
        assertBalance("800.00", destinationAccount);

        verify(accountRepository).save(account);
        verify(accountRepository).save(destinationAccount);
    }

    @Test
    void shouldNotChangeBalanceWhenTransactionIsNotPaid() {
        when(accountService.findActiveEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.INCOME,
                new BigDecimal("500.00"),
                false,
                null
        );

        TransactionDTO.Response result = transactionService.create(
                request, user
        );

        assertFalse(result.isPaid());
        assertBalance("1000.00", account);

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void shouldRejectTransferWithoutDestinationAccount() {
        when(accountService.findActiveEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.TRANSFER,
                new BigDecimal("100.00"),
                true,
                null
        );

        assertThrows(
                BusinessException.class,
                () -> transactionService.create(request, user)
        );

        verify(transactionRepository, never()).save(any(Transaction.class));
        assertBalance("1000.00", account);
    }

    @Test
    void shouldRejectTransferToSameAccount() {
        when(accountService.findActiveEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.TRANSFER,
                new BigDecimal("100.00"),
                true,
                accountId
        );

        assertThrows(
                BusinessException.class,
                () -> transactionService.create(request, user)
        );

        verify(transactionRepository, never()).save(any(Transaction.class));
        assertBalance("1000.00", account);
    }

    @Test
    void shouldUpdateTransactionAndRecalculateBalance() {
        account.setBalance(new BigDecimal("1100.00"));

        Transaction transaction = createTransaction(
                TransactionType.INCOME,
                account,
                null,
                new BigDecimal("100.00"),
                true
        );

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        when(accountService.findEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.EXPENSE,
                new BigDecimal("50.00"),
                true,
                null
        );

        TransactionDTO.Response result = transactionService.update(
                transactionId, request, user
        );

        assertEquals(TransactionType.EXPENSE, result.getType());
        assertBalance("950.00", account);

        verify(accountRepository, times(2)).save(account);
        verify(transactionRepository).save(transaction);
    }

    @Test
    void shouldDeleteTransactionAndReverseBalance() {
        Transaction transaction = createTransaction(
                TransactionType.INCOME,
                account,
                null,
                new BigDecimal("100.00"),
                true
        );

        account.setBalance(new BigDecimal("1100.00"));

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        transactionService.delete(transactionId, user);

        assertBalance("1000.00", account);

        verify(accountRepository).save(account);
        verify(transactionRepository).delete(transaction);
    }

    @Test
    void shouldUpdateTransferAndRecalculateBothBalances() {
        account.setBalance(new BigDecimal("700.00"));
        destinationAccount.setBalance(new BigDecimal("800.00"));

        Transaction transaction = createTransaction(
                TransactionType.TRANSFER,
                account,
                destinationAccount,
                new BigDecimal("300.00"),
                true
        );

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        when(accountService.findEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        when(accountService.findEntityByIdAndUser(destinationAccountId, user))
                .thenReturn(destinationAccount);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.TRANSFER,
                new BigDecimal("200.00"),
                true,
                destinationAccountId
        );

        TransactionDTO.Response result = transactionService.update(
                transactionId, request, user
        );

        assertEquals(TransactionType.TRANSFER, result.getType());
        assertBalance("800.00", account);
        assertBalance("700.00", destinationAccount);

        verify(accountRepository, times(2)).save(account);
        verify(accountRepository, times(2)).save(destinationAccount);
    }

    @Test
    void shouldUpdateUnpaidTransactionWithoutChangingBalances() {
        Transaction transaction = createTransaction(
                TransactionType.EXPENSE,
                account,
                null,
                new BigDecimal("100.00"),
                false
        );

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        when(accountService.findEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.INCOME,
                new BigDecimal("200.00"),
                false,
                null
        );

        TransactionDTO.Response result = transactionService.update(
                transactionId, request, user
        );

        assertEquals(TransactionType.INCOME, result.getType());
        assertFalse(result.isPaid());
        assertBalance("1000.00", account);

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void shouldDeleteTransferAndReverseBothBalances() {
        Transaction transaction = createTransaction(
                TransactionType.TRANSFER,
                account,
                destinationAccount,
                new BigDecimal("300.00"),
                true
        );

        account.setBalance(new BigDecimal("700.00"));
        destinationAccount.setBalance(new BigDecimal("800.00"));

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        transactionService.delete(transactionId, user);

        assertBalance("1000.00", account);
        assertBalance("500.00", destinationAccount);

        verify(accountRepository).save(account);
        verify(accountRepository).save(destinationAccount);
        verify(transactionRepository).delete(transaction);
    }

    @Test
    void shouldCreateTransactionAsPaidWhenIsPaidIsNull() {
        when(accountService.findActiveEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.INCOME,
                new BigDecimal("100.00"),
                null,
                null
        );

        TransactionDTO.Response result = transactionService.create(
                request, user
        );

        assertTrue(result.isPaid());
        assertBalance("1100.00", account);

        verify(accountRepository).save(account);
    }

    @Test
    void shouldCreateTransactionWithExistingCategory() {
        UUID categoryId = UUID.randomUUID();

        Category category = Category.builder()
                .id(categoryId)
                .user(user)
                .name("Alimentação")
                .type(CategoryType.EXPENSE)
                .icon("food")
                .color("#FF0000")
                .build();

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.EXPENSE,
                new BigDecimal("100.00"),
                true,
                null
        );

        request.setCategoryId(categoryId);

        when(accountService.findActiveEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        TransactionDTO.Response response = transactionService.create(request, user);

        assertNotNull(response.getCategory());
        assertEquals("Alimentação", response.getCategory().getName());
        assertBalance("900.00", account);

        verify(categoryRepository).findById(categoryId);
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void shouldCreateTransactionWithoutCategoryWhenCategoryDoesNotExist() {
        UUID categoryId = UUID.randomUUID();

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.EXPENSE,
                new BigDecimal("100.00"),
                true,
                null
        );

        request.setCategoryId(categoryId);

        when(accountService.findActiveEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.empty());

        TransactionDTO.Response response = transactionService.create(request, user);

        assertNull(response.getCategory());
        assertBalance("900.00", account);

        verify(categoryRepository).findById(categoryId);
        verify(transactionRepository).save(any(Transaction.class));
    }

    private TransactionDTO.Request createRequest(
            UUID accountId,
            TransactionType type,
            BigDecimal amount,
            Boolean isPaid,
            UUID destinationAccountId
    ) {
        return new TransactionDTO.Request(
                accountId,
                null,
                destinationAccountId,
                type,
                amount,
                LocalDate.now(),
                "Transação de teste",
                isPaid
        );
    }

    private Transaction createTransaction(
            TransactionType type,
            Account source,
            Account destination,
            BigDecimal amount,
            boolean isPaid
    ) {
        return Transaction.builder()
                .id(transactionId)
                .user(user)
                .account(source)
                .destinationAccount(destination)
                .type(type)
                .amount(amount)
                .transactionDate(LocalDate.now())
                .description("Transação de teste")
                .isPaid(isPaid)
                .build();
    }

    private void assertBalance(String expected, Account account) {
        assertEquals(
                0,
                new BigDecimal(expected).compareTo(account.getBalance()),
                "O saldo da conta não corresponde ao esperado."
        );
    }

    @Test
    void shouldDeleteExpenseAndReverseAccountBalance() {
        Transaction transaction = createTransaction(
                TransactionType.EXPENSE,
                account,
                null,
                new BigDecimal("150.00"),
                true
        );

        account.setBalance(new BigDecimal("850.00"));

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        transactionService.delete(transactionId, user);

        assertBalance("1000.00", account);

        verify(accountRepository).save(account);
        verify(transactionRepository).delete(transaction);
    }

    @Test
    void shouldRejectUpdateTransferWithoutDestinationAccount() {
        Transaction transaction = createTransaction(
                TransactionType.INCOME,
                account,
                null,
                new BigDecimal("100.00"),
                false
        );

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        when(accountService.findEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.TRANSFER,
                new BigDecimal("100.00"),
                false,
                null
        );

        assertThrows(
                BusinessException.class,
                () -> transactionService.update(transactionId, request, user)
        );

        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void shouldRejectUpdateTransferToSameAccount() {
        Transaction transaction = createTransaction(
                TransactionType.INCOME,
                account,
                null,
                new BigDecimal("100.00"),
                false
        );

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        when(accountService.findEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.TRANSFER,
                new BigDecimal("100.00"),
                false,
                accountId
        );

        assertThrows(
                BusinessException.class,
                () -> transactionService.update(transactionId, request, user)
        );

        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void shouldUpdateTransactionWithExistingCategory() {
        UUID categoryId = UUID.randomUUID();

        Category category = Category.builder()
                .id(categoryId)
                .user(user)
                .name("Moradia")
                .type(CategoryType.EXPENSE)
                .icon("home")
                .color("#0000FF")
                .build();

        Transaction transaction = createTransaction(
                TransactionType.EXPENSE,
                account,
                null,
                new BigDecimal("100.00"),
                false
        );

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        when(accountService.findEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.EXPENSE,
                new BigDecimal("150.00"),
                false,
                null
        );

        request.setCategoryId(categoryId);

        TransactionDTO.Response response =
                transactionService.update(transactionId, request, user);

        assertNotNull(response.getCategory());
        assertEquals("Moradia", response.getCategory().getName());

        verify(categoryRepository).findById(categoryId);
        verify(transactionRepository).save(transaction);
    }

    @Test
    void shouldUpdateTransactionWithNullCategoryWhenCategoryDoesNotExist() {
        UUID categoryId = UUID.randomUUID();

        Transaction transaction = createTransaction(
                TransactionType.EXPENSE,
                account,
                null,
                new BigDecimal("100.00"),
                false
        );

        when(transactionRepository.findByIdAndUser(transactionId, user))
                .thenReturn(Optional.of(transaction));

        when(accountService.findEntityByIdAndUser(accountId, user))
                .thenReturn(account);

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.empty());

        TransactionDTO.Request request = createRequest(
                accountId,
                TransactionType.EXPENSE,
                new BigDecimal("150.00"),
                false,
                null
        );

        request.setCategoryId(categoryId);

        TransactionDTO.Response response =
                transactionService.update(transactionId, request, user);

        assertNull(response.getCategory());

        verify(categoryRepository).findById(categoryId);
        verify(transactionRepository).save(transaction);
    }

}
