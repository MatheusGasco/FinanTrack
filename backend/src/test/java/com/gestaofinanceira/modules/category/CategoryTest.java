
package com.gestaofinanceira.modules.category;

import com.gestaofinanceira.modules.user.User;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class CategoryTest {

    @Test
    void shouldCreateCategoryWithConstructor() {
        UUID id = UUID.randomUUID();
        User user = mock(User.class);

        Category category = new Category(
                id,
                user,
                "Alimentação",
                CategoryType.EXPENSE,
                "food",
                "#FF0000",
                true
        );

        assertEquals(id, category.getId());
        assertEquals(user, category.getUser());
        assertEquals("Alimentação", category.getName());
        assertEquals(CategoryType.EXPENSE, category.getType());
        assertEquals("food", category.getIcon());
        assertEquals("#FF0000", category.getColor());
        assertTrue(category.isDefault());
    }

    @Test
    void shouldCreateCategoryWithBuilder() {
        UUID id = UUID.randomUUID();
        User user = mock(User.class);

        Category category = Category.builder()
                .id(id)
                .user(user)
                .name("Moradia")
                .type(CategoryType.EXPENSE)
                .icon("home")
                .color("#0000FF")
                .isDefault(true)
                .build();

        assertEquals(id, category.getId());
        assertEquals(user, category.getUser());
        assertEquals("Moradia", category.getName());
        assertEquals(CategoryType.EXPENSE, category.getType());
        assertEquals("home", category.getIcon());
        assertEquals("#0000FF", category.getColor());
        assertTrue(category.isDefault());
    }

    @Test
    void shouldUseFalseAsDefaultValueForDefaultCategory() {
        Category category = new Category();

        assertFalse(category.isDefault());
    }

    @Test
    void shouldUpdateAllCategoryFieldsWithSetters() {
        UUID id = UUID.randomUUID();
        User user = mock(User.class);

        Category category = new Category();

        category.setId(id);
        category.setUser(user);
        category.setName("Transporte");
        category.setType(CategoryType.EXPENSE);
        category.setIcon("car");
        category.setColor("#00FF00");
        category.setDefault(true);

        assertEquals(id, category.getId());
        assertEquals(user, category.getUser());
        assertEquals("Transporte", category.getName());
        assertEquals(CategoryType.EXPENSE, category.getType());
        assertEquals("car", category.getIcon());
        assertEquals("#00FF00", category.getColor());
        assertTrue(category.isDefault());
    }
}
