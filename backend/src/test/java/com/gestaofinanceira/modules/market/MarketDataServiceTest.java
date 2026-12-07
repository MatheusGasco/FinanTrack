
package com.gestaofinanceira.modules.market;

import com.gestaofinanceira.modules.asset.Asset;
import com.gestaofinanceira.modules.asset.AssetRepository;
import com.gestaofinanceira.modules.asset.AssetType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.junit.jupiter.api.AfterEach;
import org.mockito.MockedStatic;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

@ExtendWith(MockitoExtension.class)
class MarketDataServiceTest {

    @Mock
    private AssetRepository assetRepository;

    private MockedStatic<RestClient> restClientStatic;

    private MarketDataService marketDataService;

    private MockRestServiceServer server;

    @BeforeEach
void setUp() {
    marketDataService = new MarketDataService(assetRepository);

    RestClient.Builder builder = RestClient.builder()
            .baseUrl("https://brapi.test/api");

    server = MockRestServiceServer.bindTo(builder).build();

    restClientStatic = mockStatic(RestClient.class);
    restClientStatic.when(RestClient::builder).thenReturn(builder);

    ReflectionTestUtils.setField(
            marketDataService, "brapiBaseUrl", "https://brapi.test/api"
    );
    ReflectionTestUtils.setField(
            marketDataService, "brapiToken", ""
    );
    ReflectionTestUtils.setField(
            marketDataService, "cacheTtlSeconds", 300L
    );
}

@AfterEach
void tearDown() {
    restClientStatic.close();
}

    @Test
    void deveRejeitarTickerNulo() {
        assertThrows(
                ResponseStatusException.class,
                () -> marketDataService.getQuote(null)
        );

        verifyNoInteractions(assetRepository);
    }

    @Test
    void deveRejeitarTickerVazio() {
        assertThrows(
                ResponseStatusException.class,
                () -> marketDataService.getQuote("   ")
        );

        verifyNoInteractions(assetRepository);
    }

    @Test
    void deveRetornarCotacaoDoCache() {
        Asset asset = criarAsset(
                "PETR4",
                "Petrobras",
                "38.50",
                "1.25",
                LocalDateTime.now()
        );

        when(assetRepository.findByTickerIgnoreCase("PETR4"))
                .thenReturn(Optional.of(asset));

        MarketQuoteDTO quote = marketDataService.getQuote(" petr4 ");

        assertEquals("PETR4", quote.getTicker());
        assertEquals("Petrobras", quote.getName());
        assertEquals(new BigDecimal("38.50"), quote.getPrice());
        assertEquals(new BigDecimal("1.25"), quote.getChangePercentage());
        assertFalse(quote.isFromFallback());

        verify(assetRepository, times(1))
                .findByTickerIgnoreCase("PETR4");
        verifyNoMoreInteractions(assetRepository);
    }

    @Test
    void deveAtualizarCotacaoComDadosDaBrapi() {
        when(assetRepository.findByTickerIgnoreCase("PETR4"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty());

        when(assetRepository.save(any(Asset.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        server.expect(requestTo("https://brapi.test/api/quote/PETR4"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        """
                        {
                          "results": [
                            {
                              "symbol": "PETR4",
                              "longName": "Petrobras PN",
                              "regularMarketPrice": 38.75,
                              "regularMarketChangePercent": 2.50
                            }
                          ]
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        MarketQuoteDTO quote = marketDataService.getQuote("PETR4");

        assertEquals("PETR4", quote.getTicker());
        assertEquals("Petrobras PN", quote.getName());
        assertEquals(new BigDecimal("38.7500"), quote.getPrice());
        assertEquals(new BigDecimal("2.5000"), quote.getChangePercentage());
        assertFalse(quote.isFromFallback());

        verify(assetRepository).save(any(Asset.class));
        server.verify();
    }

    @Test
    void deveUsarShortNameQuandoLongNameForNulo() {
        when(assetRepository.findByTickerIgnoreCase("VALE3"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty());

        when(assetRepository.save(any(Asset.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        server.expect(requestTo("https://brapi.test/api/quote/VALE3"))
                .andRespond(withSuccess(
                        """
                        {
                          "results": [
                            {
                              "symbol": "VALE3",
                              "shortName": "Vale",
                              "regularMarketPrice": 65.20
                            }
                          ]
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        MarketQuoteDTO quote = marketDataService.getQuote("VALE3");

        assertEquals("Vale", quote.getName());
        assertEquals(
        0,
        quote.getChangePercentage().compareTo(BigDecimal.ZERO)
);

        server.verify();
    }

    @Test
    void deveUsarTickerComoNomeQuandoNomesNaoExistirem() {
        when(assetRepository.findByTickerIgnoreCase("ABCD3"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty());

        when(assetRepository.save(any(Asset.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        server.expect(requestTo("https://brapi.test/api/quote/ABCD3"))
                .andRespond(withSuccess(
                        """
                        {
                          "results": [
                            {
                              "symbol": "ABCD3",
                              "regularMarketPrice": 10.50
                            }
                          ]
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        MarketQuoteDTO quote = marketDataService.getQuote("ABCD3");

        assertEquals("ABCD3", quote.getName());

        server.verify();
    }

    @Test
    void deveRetornarFallbackQuandoBrapiFalhar() {
        Asset asset = criarAsset(
                "ITUB4",
                "Itaú",
                "35.00",
                "0.80",
                LocalDateTime.now().minusDays(1)
        );

        when(assetRepository.findByTickerIgnoreCase("ITUB4"))
                .thenReturn(Optional.of(asset));

        server.expect(requestTo("https://brapi.test/api/quote/ITUB4"))
                .andRespond(withServerError());

        MarketQuoteDTO quote = marketDataService.getQuote("ITUB4");

        assertEquals("ITUB4", quote.getTicker());
        assertEquals(new BigDecimal("35.00"), quote.getPrice());
        assertTrue(quote.isFromFallback());

        server.verify();
    }

    @Test
    void deveLancarErroQuandoBrapiFalharESemCotacaoArmazenada() {
        when(assetRepository.findByTickerIgnoreCase("XXXX3"))
                .thenReturn(Optional.empty());

        server.expect(requestTo("https://brapi.test/api/quote/XXXX3"))
                .andRespond(withServerError());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> marketDataService.getQuote("XXXX3")
        );

        assertEquals(503, exception.getStatusCode().value());

        server.verify();
    }

    @Test
    void deveUsarFallbackQuandoBrapiRetornarListaVazia() {
        Asset asset = criarAsset(
                "BBDC4",
                "Bradesco",
                "14.00",
                "0.50",
                LocalDateTime.now().minusDays(1)
        );

        when(assetRepository.findByTickerIgnoreCase("BBDC4"))
                .thenReturn(Optional.of(asset));

        server.expect(requestTo("https://brapi.test/api/quote/BBDC4"))
                .andRespond(withSuccess(
                        """
                        {"results": []}
                        """,
                        MediaType.APPLICATION_JSON
                ));

        MarketQuoteDTO quote = marketDataService.getQuote("BBDC4");

        assertTrue(quote.isFromFallback());
        assertEquals(new BigDecimal("14.00"), quote.getPrice());

        server.verify();
    }

    @Test
    void deveClassificarTiposDeAtivosCorretamente() {
        assertEquals(AssetType.STOCK, MarketDataService.inferAssetType("PETR4"));
        assertEquals(AssetType.FII, MarketDataService.inferAssetType("HGLG11"));
        assertEquals(AssetType.ETF, MarketDataService.inferAssetType("BOVA11"));
        assertEquals(AssetType.ETF, MarketDataService.inferAssetType("IVVB11"));
        assertEquals(AssetType.ETF, MarketDataService.inferAssetType("SMAL11"));
        assertEquals(AssetType.ETF, MarketDataService.inferAssetType("HASH11"));
        assertEquals(AssetType.BDR, MarketDataService.inferAssetType("AAPL34"));
        assertEquals(AssetType.BDR, MarketDataService.inferAssetType("MSFT35"));
    }

    private Asset criarAsset(
            String ticker,
            String name,
            String price,
            String change,
            LocalDateTime updatedAt
    ) {
        return Asset.builder()
                .id(UUID.randomUUID())
                .ticker(ticker)
                .name(name)
                .type(MarketDataService.inferAssetType(ticker))
                .currentPrice(new BigDecimal(price))
                .dailyChangePercentage(new BigDecimal(change))
                .lastPriceUpdate(updatedAt)
                .build();
    }
}
