
package com.gestaofinanceira.modules.market;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class MarketQuoteDTOTest {

    @Test
    void deveCriarObjetoComConstrutorVazio() {
        MarketQuoteDTO dto = new MarketQuoteDTO();

        assertNull(dto.getTicker());
        assertNull(dto.getName());
        assertNull(dto.getPrice());
        assertNull(dto.getChangePercentage());
        assertNull(dto.getUpdatedAt());
        assertFalse(dto.isFromFallback());
    }

    @Test
    void deveCriarObjetoComConstrutorCompleto() {
        LocalDateTime updatedAt = LocalDateTime.now();

        MarketQuoteDTO dto = new MarketQuoteDTO(
                "PETR4",
                "Petrobras",
                new BigDecimal("38.50"),
                new BigDecimal("2.35"),
                updatedAt,
                true
        );

        assertEquals("PETR4", dto.getTicker());
        assertEquals("Petrobras", dto.getName());
        assertEquals(new BigDecimal("38.50"), dto.getPrice());
        assertEquals(new BigDecimal("2.35"), dto.getChangePercentage());
        assertEquals(updatedAt, dto.getUpdatedAt());
        assertTrue(dto.isFromFallback());
    }

    @Test
    void deveCriarObjetoComBuilderCompleto() {
        LocalDateTime updatedAt = LocalDateTime.now();

        MarketQuoteDTO dto = MarketQuoteDTO.builder()
                .ticker("VALE3")
                .name("Vale")
                .price(new BigDecimal("62.80"))
                .changePercentage(new BigDecimal("-1.25"))
                .updatedAt(updatedAt)
                .fromFallback(true)
                .build();

        assertEquals("VALE3", dto.getTicker());
        assertEquals("Vale", dto.getName());
        assertEquals(new BigDecimal("62.80"), dto.getPrice());
        assertEquals(new BigDecimal("-1.25"), dto.getChangePercentage());
        assertEquals(updatedAt, dto.getUpdatedAt());
        assertTrue(dto.isFromFallback());
    }

    @Test
    void deveUsarValoresPadraoNoBuilder() {
        MarketQuoteDTO dto = MarketQuoteDTO.builder().build();

        assertNull(dto.getTicker());
        assertNull(dto.getName());
        assertNull(dto.getPrice());
        assertNull(dto.getChangePercentage());
        assertNull(dto.getUpdatedAt());
        assertFalse(dto.isFromFallback());
    }

    @Test
    void devePermitirAlterarTodosOsAtributos() {
        MarketQuoteDTO dto = new MarketQuoteDTO();

        LocalDateTime updatedAt = LocalDateTime.now();

        dto.setTicker("ITUB4");
        dto.setName("Itaú Unibanco");
        dto.setPrice(new BigDecimal("35.90"));
        dto.setChangePercentage(new BigDecimal("1.80"));
        dto.setUpdatedAt(updatedAt);
        dto.setFromFallback(true);

        assertEquals("ITUB4", dto.getTicker());
        assertEquals("Itaú Unibanco", dto.getName());
        assertEquals(new BigDecimal("35.90"), dto.getPrice());
        assertEquals(new BigDecimal("1.80"), dto.getChangePercentage());
        assertEquals(updatedAt, dto.getUpdatedAt());
        assertTrue(dto.isFromFallback());
    }
}
