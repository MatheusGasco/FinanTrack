
package com.gestaofinanceira.modules.account;

import com.gestaofinanceira.modules.investment.InvestmentTransactionRepository;
import com.gestaofinanceira.modules.transaction.TransactionRepository;
import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AccountServiceTest {

    private AccountRepository accountRepository;
    private TransactionRepository transactionRepository;
    private InvestmentTransactionRepository investmentTransactionRepository;
    private AccountService accountService;

    private User user;
    private UUID accountId;
    private Account account;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        transactionRepository = mock(TransactionRepository.class);
        investmentTransactionRepository =
                mock(InvestmentTransactionRepository.class);

        accountService = new AccountService(
                accountRepository,
                transactionRepository,
                investmentTransactionRepository
        );

        user = User.builder()
                .id(UUID.randomUUID())
                .name("Matheus")
                .email("matheus@example.com")
                .password("senha")
                .build();

        accountId = UUID.randomUUID();

        account = Account.builder()
                .id(accountId)
                .user(user)
                .name("Conta principal")
                .type(AccountType.CHECKING)
                .balance(new BigDecimal("1500.00"))
                .currency("BRL")
                .color("#123456")
                .build();
    }

    @Test
    void deveListarContasAtivasDoUsuario() {
        when(accountRepository.findByUserAndArchivedFalseOrderByCreatedAtAsc(user))
                .thenReturn(List.of(account));

        List<AccountDTO.Response> result =
                accountService.listByUser(user);

        assertEquals(1, result.size());
        assertEquals(accountId, result.get(0).getId());
        assertEquals("Conta principal", result.get(0).getName());
        assertEquals(AccountType.CHECKING, result.get(0).getType());

        verify(accountRepository)
                .findByUserAndArchivedFalseOrderByCreatedAtAsc(user);
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoExistiremContasAtivas() {
        when(accountRepository.findByUserAndArchivedFalseOrderByCreatedAtAsc(user))
                .thenReturn(List.of());

        List<AccountDTO.Response> result =
                accountService.listByUser(user);

        assertTrue(result.isEmpty());
    }

    @Test
    void deveEncontrarContaDoUsuario() {
        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        Account result =
                accountService.findEntityByIdAndUser(accountId, user);

        assertEquals(accountId, result.getId());
        assertEquals("Conta principal", result.getName());
    }

    @Test
    void deveLancarExcecaoQuandoContaNaoForEncontrada() {
        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> accountService.findEntityByIdAndUser(accountId, user)
        );
    }

    @Test
    void deveEncontrarContaAtiva() {
        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        Account result =
                accountService.findActiveEntityByIdAndUser(accountId, user);

        assertEquals(accountId, result.getId());
        assertFalse(result.isArchived());
    }

    @Test
    void deveImpedirAcessoAMovimentacoesDeContaArquivada() {
        account.setArchived(true);

        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        assertThrows(
                ResourceNotFoundException.class,
                () -> accountService.findActiveEntityByIdAndUser(accountId, user)
        );
    }

    @Test
    void deveCriarContaComValoresPadrao() {
        AccountDTO.Request request = new AccountDTO.Request(
                "  Nova conta  ",
                AccountType.CHECKING,
                null,
                null,
                null
        );

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountDTO.Response result =
                accountService.create(request, user);

        assertEquals("Nova conta", result.getName());
        assertEquals(AccountType.CHECKING, result.getType());
        assertEquals(BigDecimal.ZERO, result.getBalance());
        assertEquals("BRL", result.getCurrency());
        assertEquals("#3B82F6", result.getColor());

        verify(accountRepository).save(any(Account.class));
    }

    @Test
    void deveCriarContaComValoresPersonalizados() {
        AccountDTO.Request request = new AccountDTO.Request(
                "Poupança",
                AccountType.SAVINGS,
                new BigDecimal("2500.00"),
                "USD",
                "#FF0000"
        );

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountDTO.Response result =
                accountService.create(request, user);

        assertEquals("Poupança", result.getName());
        assertEquals(AccountType.SAVINGS, result.getType());
        assertEquals(new BigDecimal("2500.00"), result.getBalance());
        assertEquals("USD", result.getCurrency());
        assertEquals("#FF0000", result.getColor());
    }

    @Test
    void deveAtualizarDadosDaContaSemAlterarSaldo() {
        AccountDTO.Request request = new AccountDTO.Request(
                "Conta atualizada",
                AccountType.SAVINGS,
                new BigDecimal("9999.00"),
                "USD",
                "#00FF00"
        );

        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountDTO.Response result =
                accountService.update(accountId, request, user);

        assertEquals("Conta atualizada", result.getName());
        assertEquals(AccountType.SAVINGS, result.getType());
        assertEquals("#00FF00", result.getColor());
        assertEquals("USD", result.getCurrency());

        // A atualização não deve alterar o saldo.
        assertEquals(
                new BigDecimal("1500.00"),
                result.getBalance()
        );
    }

    @Test
    void devePreservarCorEMoedaQuandoNovosValoresForemVazios() {
        AccountDTO.Request request = new AccountDTO.Request(
                "Conta atualizada",
                AccountType.CASH,
                null,
                " ",
                ""
        );

        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountDTO.Response result =
                accountService.update(accountId, request, user);

        assertEquals("Conta atualizada", result.getName());
        assertEquals(AccountType.CASH, result.getType());
        assertEquals("BRL", result.getCurrency());
        assertEquals("#123456", result.getColor());
    }

    @Test
    void naoDeveAtualizarContaArquivada() {
        account.setArchived(true);

        AccountDTO.Request request = new AccountDTO.Request(
                "Conta atualizada",
                AccountType.SAVINGS,
                null,
                null,
                null
        );

        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        assertThrows(
                ResourceNotFoundException.class,
                () -> accountService.update(accountId, request, user)
        );

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void deveArquivarContaQuandoPossuirTransacoes() {
        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        when(transactionRepository.existsByAccount_Id(accountId))
                .thenReturn(true);

        accountService.delete(accountId, user);

        assertTrue(account.isArchived());

        verify(accountRepository).save(account);
        verify(accountRepository, never()).delete(any(Account.class));
    }

    @Test
    void deveArquivarContaQuandoForDestinoDeTransacao() {
        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        when(transactionRepository.existsByAccount_Id(accountId))
                .thenReturn(false);

        when(transactionRepository.existsByDestinationAccount_Id(accountId))
                .thenReturn(true);

        accountService.delete(accountId, user);

        assertTrue(account.isArchived());

        verify(accountRepository).save(account);
        verify(accountRepository, never()).delete(any(Account.class));
    }

    @Test
    void deveArquivarContaQuandoPossuirMovimentacoesDeInvestimento() {
        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        when(transactionRepository.existsByAccount_Id(accountId))
                .thenReturn(false);

        when(transactionRepository.existsByDestinationAccount_Id(accountId))
                .thenReturn(false);

        when(investmentTransactionRepository.existsByAccount_Id(accountId))
                .thenReturn(true);

        accountService.delete(accountId, user);

        assertTrue(account.isArchived());

        verify(accountRepository).save(account);
        verify(accountRepository, never()).delete(any(Account.class));
    }

    @Test
    void deveExcluirDefinitivamenteContaSemMovimentacoes() {
        when(accountRepository.findByIdAndUser(accountId, user))
                .thenReturn(Optional.of(account));

        when(transactionRepository.existsByAccount_Id(accountId))
                .thenReturn(false);

        when(transactionRepository.existsByDestinationAccount_Id(accountId))
                .thenReturn(false);

        when(investmentTransactionRepository.existsByAccount_Id(accountId))
                .thenReturn(false);

        accountService.delete(accountId, user);

        verify(accountRepository).delete(account);
        verify(accountRepository, never()).save(any(Account.class));
    }
}
