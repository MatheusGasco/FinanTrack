
package com.gestaofinanceira.modules.investment;

import com.gestaofinanceira.modules.asset.Asset;
import com.gestaofinanceira.modules.asset.AssetRepository;
import com.gestaofinanceira.modules.asset.AssetType;
import com.gestaofinanceira.modules.market.MarketDataService;
import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvestmentServiceTest {

    @Mock
    private InvestmentTransactionRepository investmentRepository;

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private MarketDataService marketDataService;

    @Mock
    private com.gestaofinanceira.modules.account.AccountService accountService;

    @Mock
    private com.gestaofinanceira.modules.account.AccountRepository accountRepository;

    @InjectMocks
    private InvestmentService investmentService;

    private User mockUser;
    private Asset petr4;
    private com.gestaofinanceira.modules.account.Account mockAccount;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .id(UUID.randomUUID())
                .name("Matheus")
                .email("matheus@teste.com")
                .build();

        mockAccount = com.gestaofinanceira.modules.account.Account.builder()
                .id(UUID.randomUUID())
                .user(mockUser)
                .name("Nubank")
                .balance(new BigDecimal("5000.00"))
                .build();

        petr4 = Asset.builder()
                .id(UUID.randomUUID())
                .ticker("PETR4")
                .name("Petrobras PN")
                .type(AssetType.STOCK)
                .currentPrice(new BigDecimal("38.00"))
                .dailyChangePercentage(new BigDecimal("1.50"))
                .build();
    }

    @Test
    @DisplayName("Deve calcular Preço Médio ponderado e rentabilidade corretamente para compras consecutivas")
    void testCalculateAveragePriceAndYield() {

        InvestmentTransaction buy1 = InvestmentTransaction.builder()
                .id(UUID.randomUUID())
                .user(mockUser)
                .asset(petr4)
                .type(InvestmentTransactionType.BUY)
                .quantity(new BigDecimal("100"))
                .unitPrice(new BigDecimal("35.00"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("3500.00"))
                .transactionDate(LocalDate.now().minusDays(10))
                .build();

        InvestmentTransaction buy2 = InvestmentTransaction.builder()
                .id(UUID.randomUUID())
                .user(mockUser)
                .asset(petr4)
                .type(InvestmentTransactionType.BUY)
                .quantity(new BigDecimal("100"))
                .unitPrice(new BigDecimal("40.00"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("4000.00"))
                .transactionDate(LocalDate.now().minusDays(5))
                .build();

        when(investmentRepository.findByUserOrderByTransactionDateAscCreatedAtAsc(mockUser))
                .thenReturn(List.of(buy1, buy2));

        when(assetRepository.findByTickerIgnoreCase("PETR4"))
                .thenReturn(Optional.of(petr4));

        List<InvestmentDTO.PositionResponse> positions =
                investmentService.getPortfolioPositions(mockUser);

        assertEquals(1, positions.size());

        InvestmentDTO.PositionResponse pos = positions.get(0);

        assertEquals("PETR4", pos.getTicker());
        assertEquals(new BigDecimal("200.0000"), pos.getQuantity());
        assertEquals(new BigDecimal("37.50"), pos.getAveragePrice());
        assertEquals(new BigDecimal("7500.00"), pos.getTotalCost());
        assertEquals(new BigDecimal("7600.00"), pos.getCurrentValue());
        assertEquals(new BigDecimal("100.00"), pos.getProfitLoss());
        assertEquals(new BigDecimal("1.33"), pos.getProfitLossPercentage());
    }

    @Test
    @DisplayName("Venda parcial não altera o preço médio das cotas remanescentes")
    void testPartialSaleKeepsAveragePrice() {

        InvestmentTransaction buy = InvestmentTransaction.builder()
                .id(UUID.randomUUID())
                .user(mockUser)
                .asset(petr4)
                .type(InvestmentTransactionType.BUY)
                .quantity(new BigDecimal("100"))
                .unitPrice(new BigDecimal("30.00"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("3000.00"))
                .transactionDate(LocalDate.now().minusDays(10))
                .build();

        InvestmentTransaction sell = InvestmentTransaction.builder()
                .id(UUID.randomUUID())
                .user(mockUser)
                .asset(petr4)
                .type(InvestmentTransactionType.SELL)
                .quantity(new BigDecimal("40"))
                .unitPrice(new BigDecimal("36.00"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("1440.00"))
                .transactionDate(LocalDate.now().minusDays(2))
                .build();

        when(investmentRepository.findByUserOrderByTransactionDateAscCreatedAtAsc(mockUser))
                .thenReturn(List.of(buy, sell));

        List<InvestmentDTO.PositionResponse> positions =
                investmentService.getPortfolioPositions(mockUser);

        assertEquals(1, positions.size());

        InvestmentDTO.PositionResponse pos = positions.get(0);

        assertEquals(new BigDecimal("60.0000"), pos.getQuantity());
        assertEquals(new BigDecimal("30.00"), pos.getAveragePrice());
        assertEquals(new BigDecimal("1800.00"), pos.getTotalCost());
    }

    @Test
    @DisplayName("Ao comprar ativo (BUY), debita o valor total do investimento da conta escolhida")
    void testRecordOrderBuyDebitsAccountBalance() {

        InvestmentDTO.OrderRequest request = new InvestmentDTO.OrderRequest(
                "PETR4",
                InvestmentTransactionType.BUY,
                new BigDecimal("100"),
                new BigDecimal("35.00"),
                new BigDecimal("10.00"),
                LocalDate.now(),
                mockAccount.getId()
        );

        when(accountService.findActiveEntityByIdAndUser(mockAccount.getId(), mockUser))
                .thenReturn(mockAccount);

        when(marketDataService.getQuote("PETR4")).thenReturn(null);

        when(assetRepository.findByTickerIgnoreCase("PETR4"))
                .thenReturn(Optional.of(petr4));

        when(investmentRepository.save(any(InvestmentTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InvestmentDTO.OrderResponse response =
                investmentService.recordOrder(request, mockUser);

        assertNotNull(response);
        assertEquals(new BigDecimal("1490.00"), mockAccount.getBalance());
        assertEquals(new BigDecimal("3510.00"), response.getTotalAmount());
        assertEquals(mockAccount.getName(), response.getAccountName());

        verify(accountRepository).save(mockAccount);
        verify(investmentRepository).save(any(InvestmentTransaction.class));
    }

    @Test
    @DisplayName("Ao vender/resgatar ativo (SELL), credita o valor líquido resgatado na conta escolhida")
    void testRecordOrderSellCreditsAccountBalance() {

        InvestmentDTO.OrderRequest request = new InvestmentDTO.OrderRequest(
                "PETR4",
                InvestmentTransactionType.SELL,
                new BigDecimal("50"),
                new BigDecimal("40.00"),
                new BigDecimal("5.00"),
                LocalDate.now(),
                mockAccount.getId()
        );

        InvestmentTransaction previousBuy = InvestmentTransaction.builder()
                .id(UUID.randomUUID())
                .user(mockUser)
                .account(mockAccount)
                .asset(petr4)
                .type(InvestmentTransactionType.BUY)
                .quantity(new BigDecimal("100"))
                .unitPrice(new BigDecimal("35.00"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("3500.00"))
                .transactionDate(LocalDate.now().minusDays(5))
                .build();

        when(accountService.findActiveEntityByIdAndUser(mockAccount.getId(), mockUser))
                .thenReturn(mockAccount);

        when(marketDataService.getQuote("PETR4")).thenReturn(null);

        when(assetRepository.findByTickerIgnoreCase("PETR4"))
                .thenReturn(Optional.of(petr4));

        when(investmentRepository.findByUserAndAssetOrderByTransactionDateAscCreatedAtAsc(mockUser, petr4))
                .thenReturn(List.of(previousBuy));

        when(investmentRepository.save(any(InvestmentTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InvestmentDTO.OrderResponse response =
                investmentService.recordOrder(request, mockUser);

        assertNotNull(response);
        assertEquals(new BigDecimal("6995.00"), mockAccount.getBalance());
        assertEquals(new BigDecimal("1995.00"), response.getTotalAmount());
        assertEquals(mockAccount.getName(), response.getAccountName());

        verify(accountRepository).save(mockAccount);
        verify(investmentRepository).save(any(InvestmentTransaction.class));
    }

    @Test
    @DisplayName("Ao tentar vender quantidade superior à custódia, deve lançar BusinessException")
    void testRecordOrderSellThrowsWhenCustodyInsufficient() {

        InvestmentDTO.OrderRequest request = new InvestmentDTO.OrderRequest(
                "PETR4",
                InvestmentTransactionType.SELL,
                new BigDecimal("50"),
                new BigDecimal("40.00"),
                BigDecimal.ZERO,
                LocalDate.now(),
                mockAccount.getId()
        );

        when(marketDataService.getQuote("PETR4")).thenReturn(null);

        when(assetRepository.findByTickerIgnoreCase("PETR4"))
                .thenReturn(Optional.of(petr4));

        when(investmentRepository.findByUserAndAssetOrderByTransactionDateAscCreatedAtAsc(mockUser, petr4))
                .thenReturn(List.of());

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> investmentService.recordOrder(request, mockUser)
        );

        assertTrue(ex.getMessage().contains("Quantidade insuficiente em custódia"));
    }

    @Test
    @DisplayName("Deve listar todas as operações do usuário")
    void deveListarTodasAsOperacoesDoUsuario() {
        InvestmentTransaction transaction = InvestmentTransaction.builder()
                .id(UUID.randomUUID())
                .user(mockUser)
                .account(mockAccount)
                .asset(petr4)
                .type(InvestmentTransactionType.BUY)
                .quantity(new BigDecimal("10"))
                .unitPrice(new BigDecimal("35.00"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("350.00"))
                .transactionDate(LocalDate.now())
                .build();

        when(investmentRepository.findByUserOrderByTransactionDateDescCreatedAtDesc(mockUser))
                .thenReturn(List.of(transaction));

        List<InvestmentDTO.OrderResponse> result = investmentService.listOrders(mockUser);

        assertEquals(1, result.size());
        assertEquals("PETR4", result.get(0).getTicker());
        assertEquals("Nubank", result.get(0).getAccountName());
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando não houver operações")
    void deveRetornarListaVaziaQuandoNaoHouverOperacoes() {
        when(investmentRepository.findByUserOrderByTransactionDateDescCreatedAtDesc(mockUser))
                .thenReturn(List.of());

        List<InvestmentDTO.OrderResponse> result = investmentService.listOrders(mockUser);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Deve lançar exceção quando o ativo não existir")
    void deveLancarExcecaoQuandoAtivoNaoExistir() {
        InvestmentDTO.OrderRequest request = new InvestmentDTO.OrderRequest(
                "PETR4",
                InvestmentTransactionType.BUY,
                new BigDecimal("10"),
                new BigDecimal("35.00"),
                BigDecimal.ZERO,
                LocalDate.now(),
                mockAccount.getId()
        );

        when(marketDataService.getQuote("PETR4")).thenReturn(null);
        when(assetRepository.findByTickerIgnoreCase("PETR4"))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> investmentService.recordOrder(request, mockUser)
        );

        assertTrue(exception.getMessage().contains("Ativo não encontrado"));
    }

    @Test
    @DisplayName("Deve utilizar taxas zero quando as taxas não forem informadas")
    void deveUtilizarTaxasZeroQuandoNaoInformadas() {
        InvestmentDTO.OrderRequest request = new InvestmentDTO.OrderRequest(
                "PETR4",
                InvestmentTransactionType.BUY,
                new BigDecimal("10"),
                new BigDecimal("35.00"),
                null,
                LocalDate.now(),
                mockAccount.getId()
        );

        when(accountService.findActiveEntityByIdAndUser(mockAccount.getId(), mockUser))
                .thenReturn(mockAccount);
        when(marketDataService.getQuote("PETR4")).thenReturn(null);
        when(assetRepository.findByTickerIgnoreCase("PETR4"))
                .thenReturn(Optional.of(petr4));
        when(investmentRepository.save(any(InvestmentTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InvestmentDTO.OrderResponse response = investmentService.recordOrder(request, mockUser);

        assertEquals(BigDecimal.ZERO, response.getFees());
        assertEquals(new BigDecimal("350.00"), response.getTotalAmount());
        assertEquals(new BigDecimal("4650.00"), mockAccount.getBalance());
    }

    @Test
    @DisplayName("Deve retornar carteira vazia quando não houver operações")
    void deveRetornarCarteiraVaziaQuandoNaoHouverOperacoes() {
        when(investmentRepository.findByUserOrderByTransactionDateAscCreatedAtAsc(mockUser))
                .thenReturn(List.of());

        List<InvestmentDTO.PositionResponse> result =
                investmentService.getPortfolioPositions(mockUser);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Deve ignorar ativo cuja posição foi totalmente vendida")
    void deveIgnorarAtivoComPosicaoTotalmenteVendida() {
        InvestmentTransaction buy = InvestmentTransaction.builder()
                .id(UUID.randomUUID())
                .user(mockUser)
                .asset(petr4)
                .type(InvestmentTransactionType.BUY)
                .quantity(new BigDecimal("10"))
                .unitPrice(new BigDecimal("35.00"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("350.00"))
                .transactionDate(LocalDate.now().minusDays(5))
                .build();

        InvestmentTransaction sell = InvestmentTransaction.builder()
                .id(UUID.randomUUID())
                .user(mockUser)
                .asset(petr4)
                .type(InvestmentTransactionType.SELL)
                .quantity(new BigDecimal("10"))
                .unitPrice(new BigDecimal("40.00"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("400.00"))
                .transactionDate(LocalDate.now())
                .build();

        when(investmentRepository.findByUserOrderByTransactionDateAscCreatedAtAsc(mockUser))
                .thenReturn(List.of(buy, sell));

        List<InvestmentDTO.PositionResponse> result =
                investmentService.getPortfolioPositions(mockUser);

        assertTrue(result.isEmpty());
    }

}
