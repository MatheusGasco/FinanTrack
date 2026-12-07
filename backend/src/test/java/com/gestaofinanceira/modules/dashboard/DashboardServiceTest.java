
package com.gestaofinanceira.modules.dashboard;

import com.gestaofinanceira.modules.account.AccountDTO;
import com.gestaofinanceira.modules.account.AccountService;
import com.gestaofinanceira.modules.account.AccountType;
import com.gestaofinanceira.modules.asset.AssetType;
import com.gestaofinanceira.modules.category.Category;
import com.gestaofinanceira.modules.investment.InvestmentDTO;
import com.gestaofinanceira.modules.investment.InvestmentService;
import com.gestaofinanceira.modules.transaction.Transaction;
import com.gestaofinanceira.modules.transaction.TransactionRepository;
import com.gestaofinanceira.modules.transaction.TransactionType;
import com.gestaofinanceira.modules.account.Account;
import com.gestaofinanceira.modules.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private AccountService accountService;

    @Mock
    private InvestmentService investmentService;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private DashboardService dashboardService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(UUID.randomUUID())
                .name("Matheus")
                .email("matheus@email.com")
                .password("senha")
                .emailVerified(true)
                .build();
    }

    @Test
    void deveCalcularResumoCompletoDoDashboard() {
        when(accountService.listByUser(user)).thenReturn(List.of(
                criarContaDTO("Conta corrente", "1000.00"),
                criarContaDTO("Poupança", "500.00")
        ));

        when(investmentService.getPortfolioPositions(user)).thenReturn(List.of(
                criarPosicao("1200.00", "1000.00")
        ));

        when(transactionRepository.findByUserAndTransactionDateBetween(
                eq(user), any(LocalDate.class), any(LocalDate.class)
        )).thenReturn(List.of(
                criarTransacao(TransactionType.INCOME, "3000.00", true),
                criarTransacao(TransactionType.EXPENSE, "800.00", true),
                criarTransacao(TransactionType.INCOME, "500.00", false),
                criarTransacao(TransactionType.EXPENSE, "200.00", false)
        ));

        when(transactionRepository.findTop5ByUserOrderByTransactionDateDescCreatedAtDesc(user))
                .thenReturn(List.of());

        DashboardDTO.Summary summary = dashboardService.getSummary(user);

        assertEquals(new BigDecimal("2700.00"), summary.getTotalNetWorth());
        assertEquals(new BigDecimal("1500.00"), summary.getAvailableBalance());
        assertEquals(new BigDecimal("1200.00"), summary.getInvestedBalance());
        assertEquals(new BigDecimal("1000.00"), summary.getTotalInvestedCost());
        assertEquals(new BigDecimal("200.00"), summary.getInvestmentsProfitLoss());
        assertEquals(new BigDecimal("20.00"), summary.getInvestmentsProfitLossPercentage());
        assertEquals(new BigDecimal("3000.00"), summary.getMonthlyIncome());
        assertEquals(new BigDecimal("800.00"), summary.getMonthlyExpense());
        assertEquals(new BigDecimal("2200.00"), summary.getMonthlyResult());

        assertEquals(2, summary.getAccounts().size());
        assertEquals(1, summary.getPositions().size());
        assertTrue(summary.getRecentTransactions().isEmpty());
    }

    @Test
    void deveCalcularPrejuizoNosInvestimentos() {
        when(accountService.listByUser(user)).thenReturn(List.of());
        when(investmentService.getPortfolioPositions(user)).thenReturn(List.of(
                criarPosicao("800.00", "1000.00")
        ));

        when(transactionRepository.findByUserAndTransactionDateBetween(
                eq(user), any(LocalDate.class), any(LocalDate.class)
        )).thenReturn(List.of());

        when(transactionRepository.findTop5ByUserOrderByTransactionDateDescCreatedAtDesc(user))
                .thenReturn(List.of());

        DashboardDTO.Summary summary = dashboardService.getSummary(user);

        assertEquals(new BigDecimal("800.00"), summary.getInvestedBalance());
        assertEquals(new BigDecimal("1000.00"), summary.getTotalInvestedCost());
        assertEquals(new BigDecimal("-200.00"), summary.getInvestmentsProfitLoss());
        assertEquals(new BigDecimal("-20.00"), summary.getInvestmentsProfitLossPercentage());
    }

    @Test
    void deveRetornarPercentualZeroQuandoNaoExistirCustoInvestido() {
        when(accountService.listByUser(user)).thenReturn(List.of());
        when(investmentService.getPortfolioPositions(user)).thenReturn(List.of(
                criarPosicao("500.00", "0.00")
        ));

        when(transactionRepository.findByUserAndTransactionDateBetween(
                eq(user), any(LocalDate.class), any(LocalDate.class)
        )).thenReturn(List.of());

        when(transactionRepository.findTop5ByUserOrderByTransactionDateDescCreatedAtDesc(user))
                .thenReturn(List.of());

        DashboardDTO.Summary summary = dashboardService.getSummary(user);

        assertEquals(new BigDecimal("500.00"), summary.getInvestedBalance());
        assertEquals(0, summary.getInvestmentsProfitLossPercentage().compareTo(BigDecimal.ZERO));
    }

    @Test
    void deveRetornarResumoZeradoQuandoNaoExistiremContasNemInvestimentos() {
        when(accountService.listByUser(user)).thenReturn(List.of());
        when(investmentService.getPortfolioPositions(user)).thenReturn(List.of());

        when(transactionRepository.findByUserAndTransactionDateBetween(
                eq(user), any(LocalDate.class), any(LocalDate.class)
        )).thenReturn(List.of());

        when(transactionRepository.findTop5ByUserOrderByTransactionDateDescCreatedAtDesc(user))
                .thenReturn(List.of());

        DashboardDTO.Summary summary = dashboardService.getSummary(user);

        assertEquals(new BigDecimal("0.00"), summary.getTotalNetWorth());
        assertEquals(new BigDecimal("0.00"), summary.getAvailableBalance());
        assertEquals(new BigDecimal("0.00"), summary.getInvestedBalance());
        assertEquals(new BigDecimal("0.00"), summary.getTotalInvestedCost());
        assertEquals(new BigDecimal("0.00"), summary.getInvestmentsProfitLoss());
        assertEquals(0, summary.getInvestmentsProfitLossPercentage().compareTo(BigDecimal.ZERO));
        assertEquals(new BigDecimal("0.00"), summary.getMonthlyIncome());
        assertEquals(new BigDecimal("0.00"), summary.getMonthlyExpense());
        assertEquals(new BigDecimal("0.00"), summary.getMonthlyResult());
    }

    @Test
    void deveRetornarTransacoesRecentesConvertidas() {
        Account account = criarConta();
        Transaction transaction = Transaction.builder()
                .id(UUID.randomUUID())
                .user(user)
                .account(account)
                .type(TransactionType.INCOME)
                .amount(new BigDecimal("250.00"))
                .transactionDate(LocalDate.now())
                .description("Salário")
                .isPaid(true)
                .createdAt(LocalDateTime.now())
                .build();

        when(accountService.listByUser(user)).thenReturn(List.of());
        when(investmentService.getPortfolioPositions(user)).thenReturn(List.of());
        when(transactionRepository.findByUserAndTransactionDateBetween(
                eq(user), any(LocalDate.class), any(LocalDate.class)
        )).thenReturn(List.of());
        when(transactionRepository.findTop5ByUserOrderByTransactionDateDescCreatedAtDesc(user))
                .thenReturn(List.of(transaction));

        DashboardDTO.Summary summary = dashboardService.getSummary(user);

        assertEquals(1, summary.getRecentTransactions().size());
        assertEquals("Salário", summary.getRecentTransactions().get(0).getDescription());
        assertEquals(new BigDecimal("250.00"), summary.getRecentTransactions().get(0).getAmount());
    }

    @Test
    void deveCalcularEvolucaoMensalDosUltimosSeisMeses() {
        when(transactionRepository.findByUserAndTransactionDateBetween(
                eq(user), any(LocalDate.class), any(LocalDate.class)
        )).thenReturn(List.of(
                criarTransacao(TransactionType.INCOME, "1000.00", true),
                criarTransacao(TransactionType.EXPENSE, "300.00", true),
                criarTransacao(TransactionType.INCOME, "200.00", false)
        ));

        List<DashboardDTO.MonthlyPoint> points =
                dashboardService.getMonthlyEvolution(user);

        assertEquals(6, points.size());

        for (DashboardDTO.MonthlyPoint point : points) {
            assertNotNull(point.getMonth());
            assertEquals(new BigDecimal("1000.00"), point.getIncome());
            assertEquals(new BigDecimal("300.00"), point.getExpense());
            assertEquals(new BigDecimal("700.00"), point.getResult());
        }

        verify(transactionRepository, times(6))
                .findByUserAndTransactionDateBetween(
                        eq(user), any(LocalDate.class), any(LocalDate.class)
                );
    }

    @Test
    void deveRetornarEvolucaoZeradaQuandoNaoExistiremTransacoes() {
        when(transactionRepository.findByUserAndTransactionDateBetween(
                eq(user), any(LocalDate.class), any(LocalDate.class)
        )).thenReturn(List.of());

        List<DashboardDTO.MonthlyPoint> points =
                dashboardService.getMonthlyEvolution(user);

        assertEquals(6, points.size());

        for (DashboardDTO.MonthlyPoint point : points) {
            assertEquals(new BigDecimal("0.00"), point.getIncome());
            assertEquals(new BigDecimal("0.00"), point.getExpense());
            assertEquals(new BigDecimal("0.00"), point.getResult());
        }
    }

    @Test
    void deveConsultarOsSeisMesesEmOrdemCronologica() {
        when(transactionRepository.findByUserAndTransactionDateBetween(
                eq(user), any(LocalDate.class), any(LocalDate.class)
        )).thenReturn(List.of());

        dashboardService.getMonthlyEvolution(user);

        YearMonth current = YearMonth.now();

        for (int i = 5; i >= 0; i--) {
            YearMonth expected = current.minusMonths(i);

            verify(transactionRepository).findByUserAndTransactionDateBetween(
                    eq(user),
                    eq(expected.atDay(1)),
                    eq(expected.atEndOfMonth())
            );
        }
    }

    private AccountDTO.Response criarContaDTO(String nome, String saldo) {
        return new AccountDTO.Response(
                UUID.randomUUID(),
                nome,
                AccountType.CHECKING,
                new BigDecimal(saldo),
                "BRL",
                "#3B82F6",
                LocalDateTime.now()
        );
    }

    private InvestmentDTO.PositionResponse criarPosicao(
            String valorAtual,
            String custoTotal
    ) {
        return InvestmentDTO.PositionResponse.builder()
                .assetId(UUID.randomUUID())
                .ticker("PETR4")
                .name("Petrobras")
                .type(AssetType.STOCK)
                .quantity(BigDecimal.ONE)
                .averagePrice(new BigDecimal(custoTotal))
                .totalCost(new BigDecimal(custoTotal))
                .currentPrice(new BigDecimal(valorAtual))
                .currentValue(new BigDecimal(valorAtual))
                .profitLoss(new BigDecimal(valorAtual).subtract(new BigDecimal(custoTotal)))
                .profitLossPercentage(BigDecimal.ZERO)
                .dailyChangePercentage(BigDecimal.ZERO)
                .build();
    }

    private Transaction criarTransacao(
            TransactionType type,
            String amount,
            boolean paid
    ) {
        return Transaction.builder()
                .id(UUID.randomUUID())
                .user(user)
                .type(type)
                .amount(new BigDecimal(amount))
                .transactionDate(LocalDate.now())
                .description("Transação de teste")
                .isPaid(paid)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private Account criarConta() {
        return Account.builder()
                .id(UUID.randomUUID())
                .user(user)
                .name("Conta corrente")
                .type(AccountType.CHECKING)
                .balance(new BigDecimal("1000.00"))
                .currency("BRL")
                .color("#3B82F6")
                .createdAt(LocalDateTime.now())
                .build();
    }
}
