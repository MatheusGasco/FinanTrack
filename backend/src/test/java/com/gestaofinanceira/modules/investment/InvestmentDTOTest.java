
package com.gestaofinanceira.modules.investment;

import com.gestaofinanceira.modules.asset.Asset;
import com.gestaofinanceira.modules.asset.AssetType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InvestmentDTOTest {

    @Test
    @DisplayName("Deve testar construtores e getters e setters de OrderRequest")
    void deveTestarOrderRequest() {
        UUID accountId = UUID.randomUUID();
        LocalDate date = LocalDate.now();

        InvestmentDTO.OrderRequest request = new InvestmentDTO.OrderRequest(
                "PETR4",
                InvestmentTransactionType.BUY,
                new BigDecimal("10"),
                new BigDecimal("35.00"),
                BigDecimal.ZERO,
                date,
                accountId
        );

        assertEquals("PETR4", request.getTicker());
        assertEquals(InvestmentTransactionType.BUY, request.getType());
        assertEquals(new BigDecimal("10"), request.getQuantity());
        assertEquals(new BigDecimal("35.00"), request.getUnitPrice());
        assertEquals(BigDecimal.ZERO, request.getFees());
        assertEquals(date, request.getTransactionDate());
        assertEquals(accountId, request.getAccountId());

        request.setTicker("VALE3");
        request.setType(InvestmentTransactionType.SELL);
        request.setQuantity(new BigDecimal("20"));
        request.setUnitPrice(new BigDecimal("60"));
        request.setFees(new BigDecimal("2"));
        request.setTransactionDate(date.plusDays(1));
        request.setAccountId(null);

        assertEquals("VALE3", request.getTicker());
        assertEquals(InvestmentTransactionType.SELL, request.getType());
        assertEquals(new BigDecimal("20"), request.getQuantity());
        assertEquals(new BigDecimal("60"), request.getUnitPrice());
        assertEquals(new BigDecimal("2"), request.getFees());
        assertEquals(date.plusDays(1), request.getTransactionDate());
        assertNull(request.getAccountId());

        InvestmentDTO.OrderRequest empty = new InvestmentDTO.OrderRequest();
        assertNull(empty.getTicker());

        InvestmentDTO.OrderRequest withoutAccount = new InvestmentDTO.OrderRequest(
                "ITUB4",
                InvestmentTransactionType.BUY,
                BigDecimal.ONE,
                new BigDecimal("30"),
                null,
                date
        );

        assertEquals("ITUB4", withoutAccount.getTicker());
        assertNull(withoutAccount.getAccountId());
    }

    @Test
    @DisplayName("Deve testar construtores e getters e setters de OrderResponse")
    void deveTestarOrderResponse() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        LocalDate date = LocalDate.now();
        LocalDateTime createdAt = LocalDateTime.now();

        InvestmentDTO.OrderResponse response = new InvestmentDTO.OrderResponse(
                id,
                "PETR4",
                "Petrobras PN",
                AssetType.STOCK,
                InvestmentTransactionType.BUY,
                new BigDecimal("10"),
                new BigDecimal("35"),
                BigDecimal.ZERO,
                new BigDecimal("350"),
                date,
                createdAt,
                accountId,
                "Nubank"
        );

        assertEquals(id, response.getId());
        assertEquals("PETR4", response.getTicker());
        assertEquals("Petrobras PN", response.getAssetName());
        assertEquals(AssetType.STOCK, response.getAssetType());
        assertEquals(InvestmentTransactionType.BUY, response.getType());
        assertEquals(new BigDecimal("10"), response.getQuantity());
        assertEquals(new BigDecimal("35"), response.getUnitPrice());
        assertEquals(BigDecimal.ZERO, response.getFees());
        assertEquals(new BigDecimal("350"), response.getTotalAmount());
        assertEquals(date, response.getTransactionDate());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals(accountId, response.getAccountId());
        assertEquals("Nubank", response.getAccountName());

        response.setId(null);
        response.setTicker("VALE3");
        response.setAssetName("Vale");
        response.setAssetType(AssetType.BDR);
        response.setType(InvestmentTransactionType.SELL);
        response.setQuantity(new BigDecimal("5"));
        response.setUnitPrice(new BigDecimal("60"));
        response.setFees(new BigDecimal("1"));
        response.setTotalAmount(new BigDecimal("299"));
        response.setTransactionDate(date.plusDays(1));
        response.setCreatedAt(createdAt.plusDays(1));
        response.setAccountId(null);
        response.setAccountName(null);

        assertNull(response.getId());
        assertEquals("VALE3", response.getTicker());
        assertEquals("Vale", response.getAssetName());
        assertEquals(AssetType.BDR, response.getAssetType());
        assertEquals(InvestmentTransactionType.SELL, response.getType());
        assertEquals(new BigDecimal("5"), response.getQuantity());
        assertEquals(new BigDecimal("60"), response.getUnitPrice());
        assertEquals(new BigDecimal("1"), response.getFees());
        assertEquals(new BigDecimal("299"), response.getTotalAmount());
        assertEquals(date.plusDays(1), response.getTransactionDate());
        assertEquals(createdAt.plusDays(1), response.getCreatedAt());
        assertNull(response.getAccountId());
        assertNull(response.getAccountName());

        InvestmentDTO.OrderResponse withoutAccount = new InvestmentDTO.OrderResponse(
                id, "ITUB4", "Itaú", AssetType.STOCK,
                InvestmentTransactionType.BUY, BigDecimal.ONE,
                new BigDecimal("30"), BigDecimal.ZERO,
                new BigDecimal("30"), date, createdAt
        );

        assertNull(withoutAccount.getAccountId());
        assertNull(withoutAccount.getAccountName());

        assertNull(new InvestmentDTO.OrderResponse().getTicker());
    }

    @Test
    @DisplayName("Deve converter transação com conta para OrderResponse")
    void deveConverterTransacaoComConta() {
        UUID id = UUID.randomUUID();

        com.gestaofinanceira.modules.user.User user =
                com.gestaofinanceira.modules.user.User.builder()
                        .id(UUID.randomUUID())
                        .name("Teste")
                        .email("teste@teste.com")
                        .build();

        com.gestaofinanceira.modules.account.Account account =
                com.gestaofinanceira.modules.account.Account.builder()
                        .id(UUID.randomUUID())
                        .user(user)
                        .name("Nubank")
                        .build();

        Asset asset = Asset.builder()
                .id(UUID.randomUUID())
                .ticker("PETR4")
                .name("Petrobras PN")
                .type(AssetType.STOCK)
                .build();

        InvestmentTransaction transaction = InvestmentTransaction.builder()
                .id(id)
                .user(user)
                .account(account)
                .asset(asset)
                .type(InvestmentTransactionType.BUY)
                .quantity(new BigDecimal("10"))
                .unitPrice(new BigDecimal("35"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("350"))
                .transactionDate(LocalDate.now())
                .createdAt(LocalDateTime.now())
                .build();

        InvestmentDTO.OrderResponse response =
                InvestmentDTO.OrderResponse.fromEntity(transaction);

        assertEquals(id, response.getId());
        assertEquals("PETR4", response.getTicker());
        assertEquals("Petrobras PN", response.getAssetName());
        assertEquals(account.getId(), response.getAccountId());
        assertEquals("Nubank", response.getAccountName());
    }

    @Test
    @DisplayName("Deve converter transação sem conta para OrderResponse")
    void deveConverterTransacaoSemConta() {
        com.gestaofinanceira.modules.user.User user =
                com.gestaofinanceira.modules.user.User.builder()
                        .id(UUID.randomUUID())
                        .name("Teste")
                        .email("teste@teste.com")
                        .build();

        Asset asset = Asset.builder()
                .id(UUID.randomUUID())
                .ticker("VALE3")
                .name("Vale")
                .type(AssetType.STOCK)
                .build();

        InvestmentTransaction transaction = InvestmentTransaction.builder()
                .id(UUID.randomUUID())
                .user(user)
                .asset(asset)
                .type(InvestmentTransactionType.BUY)
                .quantity(BigDecimal.ONE)
                .unitPrice(new BigDecimal("60"))
                .fees(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("60"))
                .transactionDate(LocalDate.now())
                .build();

        InvestmentDTO.OrderResponse response =
                InvestmentDTO.OrderResponse.fromEntity(transaction);

        assertNull(response.getAccountId());
        assertNull(response.getAccountName());
        assertEquals("VALE3", response.getTicker());
    }

    @Test
    @DisplayName("Deve testar construtores, builder, getters e setters de PositionResponse")
    void deveTestarPositionResponse() {
        UUID assetId = UUID.randomUUID();

        InvestmentDTO.PositionResponse response =
                InvestmentDTO.PositionResponse.builder()
                        .assetId(assetId)
                        .ticker("PETR4")
                        .name("Petrobras")
                        .type(AssetType.STOCK)
                        .quantity(new BigDecimal("10"))
                        .averagePrice(new BigDecimal("35"))
                        .totalCost(new BigDecimal("350"))
                        .currentPrice(new BigDecimal("40"))
                        .currentValue(new BigDecimal("400"))
                        .profitLoss(new BigDecimal("50"))
                        .profitLossPercentage(new BigDecimal("14.29"))
                        .dailyChangePercentage(new BigDecimal("1.50"))
                        .build();

        assertEquals(assetId, response.getAssetId());
        assertEquals("PETR4", response.getTicker());
        assertEquals("Petrobras", response.getName());
        assertEquals(AssetType.STOCK, response.getType());
        assertEquals(new BigDecimal("10"), response.getQuantity());
        assertEquals(new BigDecimal("35"), response.getAveragePrice());
        assertEquals(new BigDecimal("350"), response.getTotalCost());
        assertEquals(new BigDecimal("40"), response.getCurrentPrice());
        assertEquals(new BigDecimal("400"), response.getCurrentValue());
        assertEquals(new BigDecimal("50"), response.getProfitLoss());
        assertEquals(new BigDecimal("14.29"), response.getProfitLossPercentage());
        assertEquals(new BigDecimal("1.50"), response.getDailyChangePercentage());

        response.setAssetId(null);
        response.setTicker("VALE3");
        response.setName("Vale");
        response.setType(AssetType.BDR);
        response.setQuantity(new BigDecimal("20"));
        response.setAveragePrice(new BigDecimal("60"));
        response.setTotalCost(new BigDecimal("1200"));
        response.setCurrentPrice(new BigDecimal("65"));
        response.setCurrentValue(new BigDecimal("1300"));
        response.setProfitLoss(new BigDecimal("100"));
        response.setProfitLossPercentage(new BigDecimal("8.33"));
        response.setDailyChangePercentage(new BigDecimal("2"));

        assertNull(response.getAssetId());
        assertEquals("VALE3", response.getTicker());
        assertEquals("Vale", response.getName());
        assertEquals(AssetType.BDR, response.getType());
        assertEquals(new BigDecimal("20"), response.getQuantity());
        assertEquals(new BigDecimal("60"), response.getAveragePrice());
        assertEquals(new BigDecimal("1200"), response.getTotalCost());
        assertEquals(new BigDecimal("65"), response.getCurrentPrice());
        assertEquals(new BigDecimal("1300"), response.getCurrentValue());
        assertEquals(new BigDecimal("100"), response.getProfitLoss());
        assertEquals(new BigDecimal("8.33"), response.getProfitLossPercentage());
        assertEquals(new BigDecimal("2"), response.getDailyChangePercentage());

        InvestmentDTO.PositionResponse direct = new InvestmentDTO.PositionResponse(
                assetId, "ITUB4", "Itaú", AssetType.STOCK,
                BigDecimal.ONE, new BigDecimal("30"),
                new BigDecimal("30"), new BigDecimal("32"),
                new BigDecimal("32"), new BigDecimal("2"),
                new BigDecimal("6.67"), BigDecimal.ZERO
        );

        assertEquals("ITUB4", direct.getTicker());
        assertNull(new InvestmentDTO.PositionResponse().getTicker());
    }
}
