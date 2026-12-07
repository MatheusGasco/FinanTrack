
package com.gestaofinanceira.modules.market;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BrapiResponseTest {

    @Test
    void deveCriarRespostaComConstrutorVazio() {
        BrapiResponse response = new BrapiResponse();

        assertNull(response.getResults());
    }

    @Test
    void deveCriarRespostaComConstrutorCompleto() {
        BrapiResponse.Result result = new BrapiResponse.Result();
        List<BrapiResponse.Result> results = List.of(result);

        BrapiResponse response = new BrapiResponse(results);

        assertSame(results, response.getResults());
    }

    @Test
    void deveAlterarEConsultarResultadosDaResposta() {
        BrapiResponse response = new BrapiResponse();
        List<BrapiResponse.Result> results = List.of(
                new BrapiResponse.Result()
        );

        response.setResults(results);

        assertSame(results, response.getResults());
    }

    @Test
    void deveCriarResultComConstrutorVazio() {
        BrapiResponse.Result result = new BrapiResponse.Result();

        assertNull(result.getSymbol());
        assertNull(result.getShortName());
        assertNull(result.getLongName());
        assertNull(result.getRegularMarketPrice());
        assertNull(result.getRegularMarketChangePercent());
        assertNull(result.getRegularMarketTime());
    }

    @Test
    void deveCriarResultComConstrutorCompleto() {
        BigDecimal price = new BigDecimal("38.50");
        BigDecimal change = new BigDecimal("2.35");

        BrapiResponse.Result result = new BrapiResponse.Result(
                "PETR4",
                "Petrobras PN",
                "Petrobras",
                price,
                change,
                "2026-11-26 15:00:00"
        );

        assertEquals("PETR4", result.getSymbol());
        assertEquals("Petrobras PN", result.getShortName());
        assertEquals("Petrobras", result.getLongName());
        assertEquals(price, result.getRegularMarketPrice());
        assertEquals(change, result.getRegularMarketChangePercent());
        assertEquals("2026-11-26 15:00:00", result.getRegularMarketTime());
    }

    @Test
    void deveAlterarEConsultarTodosOsAtributosDeResult() {
        BrapiResponse.Result result = new BrapiResponse.Result();

        BigDecimal price = new BigDecimal("65.20");
        BigDecimal change = new BigDecimal("-1.50");

        result.setSymbol("VALE3");
        result.setShortName("Vale");
        result.setLongName("Vale S.A.");
        result.setRegularMarketPrice(price);
        result.setRegularMarketChangePercent(change);
        result.setRegularMarketTime("2026-11-26 14:30:00");

        assertEquals("VALE3", result.getSymbol());
        assertEquals("Vale", result.getShortName());
        assertEquals("Vale S.A.", result.getLongName());
        assertEquals(price, result.getRegularMarketPrice());
        assertEquals(change, result.getRegularMarketChangePercent());
        assertEquals("2026-11-26 14:30:00", result.getRegularMarketTime());
    }
}
