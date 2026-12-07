
package com.gestaofinanceira.modules.dashboard;

import com.gestaofinanceira.modules.account.AccountDTO;
import com.gestaofinanceira.modules.investment.InvestmentDTO;
import com.gestaofinanceira.modules.transaction.TransactionDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DashboardDTOTest {

    @Test
    void shouldCreateSummaryWithEmptyConstructor() {
        DashboardDTO.Summary summary = new DashboardDTO.Summary();

        assertNull(summary.getTotalNetWorth());
        assertNull(summary.getAvailableBalance());
        assertNull(summary.getInvestedBalance());
        assertNull(summary.getTotalInvestedCost());
        assertNull(summary.getInvestmentsProfitLoss());
        assertNull(summary.getInvestmentsProfitLossPercentage());
        assertNull(summary.getMonthlyIncome());
        assertNull(summary.getMonthlyExpense());
        assertNull(summary.getMonthlyResult());
        assertNull(summary.getAccounts());
        assertNull(summary.getPositions());
        assertNull(summary.getRecentTransactions());
    }

    @Test
    void shouldCreateSummaryWithFullConstructor() {
        BigDecimal totalNetWorth = new BigDecimal("10000.00");
        BigDecimal availableBalance = new BigDecimal("3000.00");
        BigDecimal investedBalance = new BigDecimal("7000.00");
        BigDecimal totalInvestedCost = new BigDecimal("6000.00");
        BigDecimal profitLoss = new BigDecimal("1000.00");
        BigDecimal profitLossPercentage = new BigDecimal("16.67");
        BigDecimal monthlyIncome = new BigDecimal("5000.00");
        BigDecimal monthlyExpense = new BigDecimal("2000.00");
        BigDecimal monthlyResult = new BigDecimal("3000.00");

        List<AccountDTO.Response> accounts = List.of();
        List<InvestmentDTO.PositionResponse> positions = List.of();
        List<TransactionDTO.Response> transactions = List.of();

        DashboardDTO.Summary summary = new DashboardDTO.Summary(
                totalNetWorth,
                availableBalance,
                investedBalance,
                totalInvestedCost,
                profitLoss,
                profitLossPercentage,
                monthlyIncome,
                monthlyExpense,
                monthlyResult,
                accounts,
                positions,
                transactions
        );

        assertEquals(totalNetWorth, summary.getTotalNetWorth());
        assertEquals(availableBalance, summary.getAvailableBalance());
        assertEquals(investedBalance, summary.getInvestedBalance());
        assertEquals(totalInvestedCost, summary.getTotalInvestedCost());
        assertEquals(profitLoss, summary.getInvestmentsProfitLoss());
        assertEquals(profitLossPercentage, summary.getInvestmentsProfitLossPercentage());
        assertEquals(monthlyIncome, summary.getMonthlyIncome());
        assertEquals(monthlyExpense, summary.getMonthlyExpense());
        assertEquals(monthlyResult, summary.getMonthlyResult());
        assertSame(accounts, summary.getAccounts());
        assertSame(positions, summary.getPositions());
        assertSame(transactions, summary.getRecentTransactions());
    }

    @Test
    void shouldBuildSummaryWithAllFields() {
        BigDecimal value = new BigDecimal("100.00");
        List<AccountDTO.Response> accounts = List.of();
        List<InvestmentDTO.PositionResponse> positions = List.of();
        List<TransactionDTO.Response> transactions = List.of();

        DashboardDTO.Summary summary = DashboardDTO.Summary.builder()
                .totalNetWorth(value)
                .availableBalance(value)
                .investedBalance(value)
                .totalInvestedCost(value)
                .investmentsProfitLoss(value)
                .investmentsProfitLossPercentage(value)
                .monthlyIncome(value)
                .monthlyExpense(value)
                .monthlyResult(value)
                .accounts(accounts)
                .positions(positions)
                .recentTransactions(transactions)
                .build();

        assertEquals(value, summary.getTotalNetWorth());
        assertEquals(value, summary.getAvailableBalance());
        assertEquals(value, summary.getInvestedBalance());
        assertEquals(value, summary.getTotalInvestedCost());
        assertEquals(value, summary.getInvestmentsProfitLoss());
        assertEquals(value, summary.getInvestmentsProfitLossPercentage());
        assertEquals(value, summary.getMonthlyIncome());
        assertEquals(value, summary.getMonthlyExpense());
        assertEquals(value, summary.getMonthlyResult());
        assertSame(accounts, summary.getAccounts());
        assertSame(positions, summary.getPositions());
        assertSame(transactions, summary.getRecentTransactions());
    }

    @Test
    void shouldSetAndGetAllSummaryFields() {
        DashboardDTO.Summary summary = new DashboardDTO.Summary();

        BigDecimal value = new BigDecimal("250.00");
        List<AccountDTO.Response> accounts = List.of();
        List<InvestmentDTO.PositionResponse> positions = List.of();
        List<TransactionDTO.Response> transactions = List.of();

        summary.setTotalNetWorth(value);
        summary.setAvailableBalance(value);
        summary.setInvestedBalance(value);
        summary.setTotalInvestedCost(value);
        summary.setInvestmentsProfitLoss(value);
        summary.setInvestmentsProfitLossPercentage(value);
        summary.setMonthlyIncome(value);
        summary.setMonthlyExpense(value);
        summary.setMonthlyResult(value);
        summary.setAccounts(accounts);
        summary.setPositions(positions);
        summary.setRecentTransactions(transactions);

        assertEquals(value, summary.getTotalNetWorth());
        assertEquals(value, summary.getAvailableBalance());
        assertEquals(value, summary.getInvestedBalance());
        assertEquals(value, summary.getTotalInvestedCost());
        assertEquals(value, summary.getInvestmentsProfitLoss());
        assertEquals(value, summary.getInvestmentsProfitLossPercentage());
        assertEquals(value, summary.getMonthlyIncome());
        assertEquals(value, summary.getMonthlyExpense());
        assertEquals(value, summary.getMonthlyResult());
        assertSame(accounts, summary.getAccounts());
        assertSame(positions, summary.getPositions());
        assertSame(transactions, summary.getRecentTransactions());
    }

    @Test
    void shouldCreateMonthlyPointWithEmptyConstructor() {
        DashboardDTO.MonthlyPoint point = new DashboardDTO.MonthlyPoint();

        assertNull(point.getMonth());
        assertNull(point.getIncome());
        assertNull(point.getExpense());
        assertNull(point.getResult());
    }

    @Test
    void shouldCreateMonthlyPointWithFullConstructor() {
        BigDecimal income = new BigDecimal("5000.00");
        BigDecimal expense = new BigDecimal("2000.00");
        BigDecimal result = new BigDecimal("3000.00");

        DashboardDTO.MonthlyPoint point = new DashboardDTO.MonthlyPoint(
                "Nov/2026", income, expense, result
        );

        assertEquals("Nov/2026", point.getMonth());
        assertEquals(income, point.getIncome());
        assertEquals(expense, point.getExpense());
        assertEquals(result, point.getResult());
    }

    @Test
    void shouldBuildMonthlyPointWithAllFields() {
        BigDecimal income = new BigDecimal("6000.00");
        BigDecimal expense = new BigDecimal("2500.00");
        BigDecimal result = new BigDecimal("3500.00");

        DashboardDTO.MonthlyPoint point = DashboardDTO.MonthlyPoint.builder()
                .month("Dez/2026")
                .income(income)
                .expense(expense)
                .result(result)
                .build();

        assertEquals("Dez/2026", point.getMonth());
        assertEquals(income, point.getIncome());
        assertEquals(expense, point.getExpense());
        assertEquals(result, point.getResult());
    }

    @Test
    void shouldBuildMonthlyPointWithDefaultValues() {
        DashboardDTO.MonthlyPoint point = DashboardDTO.MonthlyPoint.builder().build();

        assertNull(point.getMonth());
        assertNull(point.getIncome());
        assertNull(point.getExpense());
        assertNull(point.getResult());
    }

    @Test
    void shouldSetAndGetAllMonthlyPointFields() {
        DashboardDTO.MonthlyPoint point = new DashboardDTO.MonthlyPoint();

        BigDecimal income = new BigDecimal("7000.00");
        BigDecimal expense = new BigDecimal("3000.00");
        BigDecimal result = new BigDecimal("4000.00");

        point.setMonth("Jan/2027");
        point.setIncome(income);
        point.setExpense(expense);
        point.setResult(result);

        assertEquals("Jan/2027", point.getMonth());
        assertEquals(income, point.getIncome());
        assertEquals(expense, point.getExpense());
        assertEquals(result, point.getResult());
    }

}
