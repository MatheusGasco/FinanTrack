
package com.gestaofinanceira.modules.category;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CategoryDTOTest {

    @Test
    void deveCriarResponsePeloConstrutor() {
        UUID id = UUID.randomUUID();

        CategoryDTO.Response response = new CategoryDTO.Response(
                id,
                "Alimentação",
                CategoryType.EXPENSE,
                "utensils",
                "#FF0000",
                true
        );

        assertEquals(id, response.getId());
        assertEquals("Alimentação", response.getName());
        assertEquals(CategoryType.EXPENSE, response.getType());
        assertEquals("utensils", response.getIcon());
        assertEquals("#FF0000", response.getColor());
        assertTrue(response.isDefault());
    }

    @Test
    void deveCriarResponseVazio() {
        CategoryDTO.Response response = new CategoryDTO.Response();

        assertNull(response.getId());
        assertNull(response.getName());
        assertNull(response.getType());
        assertNull(response.getIcon());
        assertNull(response.getColor());
        assertFalse(response.isDefault());
    }

    @Test
    void deveConverterEntityParaResponse() {
        UUID id = UUID.randomUUID();

        Category category = Category.builder()
                .id(id)
                .name("Salário")
                .type(CategoryType.INCOME)
                .icon("wallet")
                .color("#00FF00")
                .isDefault(true)
                .build();

        CategoryDTO.Response response = CategoryDTO.Response.fromEntity(category);

        assertEquals(id, response.getId());
        assertEquals("Salário", response.getName());
        assertEquals(CategoryType.INCOME, response.getType());
        assertEquals("wallet", response.getIcon());
        assertEquals("#00FF00", response.getColor());
        assertTrue(response.isDefault());
    }

    @Test
    void deveExecutarGettersESettersDoResponse() {
        CategoryDTO.Response response = new CategoryDTO.Response();

        UUID id = UUID.randomUUID();

        response.setId(id);
        response.setName("Transporte");
        response.setType(CategoryType.EXPENSE);
        response.setIcon("car");
        response.setColor("#0000FF");
        response.setDefault(true);

        assertEquals(id, response.getId());
        assertEquals("Transporte", response.getName());
        assertEquals(CategoryType.EXPENSE, response.getType());
        assertEquals("car", response.getIcon());
        assertEquals("#0000FF", response.getColor());
        assertTrue(response.isDefault());
    }

    @Test
    void deveCriarRequestPeloConstrutor() {
        CategoryDTO.Request request = new CategoryDTO.Request(
                "Moradia",
                CategoryType.EXPENSE,
                "home",
                "#123456"
        );

        assertEquals("Moradia", request.getName());
        assertEquals(CategoryType.EXPENSE, request.getType());
        assertEquals("home", request.getIcon());
        assertEquals("#123456", request.getColor());
    }

    @Test
    void deveCriarRequestVazio() {
        CategoryDTO.Request request = new CategoryDTO.Request();

        assertNull(request.getName());
        assertNull(request.getType());
        assertNull(request.getIcon());
        assertNull(request.getColor());
    }

    @Test
    void deveExecutarGettersESettersDoRequest() {
        CategoryDTO.Request request = new CategoryDTO.Request();

        request.setName("Lazer");
        request.setType(CategoryType.EXPENSE);
        request.setIcon("gamepad");
        request.setColor("#654321");

        assertEquals("Lazer", request.getName());
        assertEquals(CategoryType.EXPENSE, request.getType());
        assertEquals("gamepad", request.getIcon());
        assertEquals("#654321", request.getColor());
    }
}
