
package com.gestaofinanceira.modules.category;

import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private User user;

    private CategoryService categoryService;

    private final UUID categoryId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryRepository);
    }

    @Test
    void shouldListAllAvailableCategories() {
        Category category = createCategory(
                "Alimentação",
                CategoryType.EXPENSE,
                "utensils",
                "#FF0000",
                false
        );

        when(categoryRepository.findAllAvailableForUser(user))
                .thenReturn(List.of(category));

        List<CategoryDTO.Response> result =
                categoryService.listAllAvailable(user);

        assertEquals(1, result.size());
        assertEquals("Alimentação", result.get(0).getName());
        assertEquals(CategoryType.EXPENSE, result.get(0).getType());
        assertEquals("utensils", result.get(0).getIcon());
        assertEquals("#FF0000", result.get(0).getColor());
        assertFalse(result.get(0).isDefault());

        verify(categoryRepository).findAllAvailableForUser(user);
    }

    @Test
    void shouldReturnEmptyListWhenThereAreNoCategories() {
        when(categoryRepository.findAllAvailableForUser(user))
                .thenReturn(List.of());

        List<CategoryDTO.Response> result =
                categoryService.listAllAvailable(user);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldMapDefaultCategoryCorrectly() {
        Category category = createCategory(
                "Salário",
                CategoryType.INCOME,
                "wallet",
                "#00AA00",
                true
        );

        when(categoryRepository.findAllAvailableForUser(user))
                .thenReturn(List.of(category));

        List<CategoryDTO.Response> result =
                categoryService.listAllAvailable(user);

        assertTrue(result.get(0).isDefault());
        assertEquals("Salário", result.get(0).getName());
    }

    @Test
    void shouldFindCategoryById() {
        Category category = createCategory(
                "Transporte",
                CategoryType.EXPENSE,
                "car",
                "#0000FF",
                false
        );

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        Category result = categoryService.findEntityById(categoryId);

        assertNotNull(result);
        assertEquals("Transporte", result.getName());
        assertEquals(CategoryType.EXPENSE, result.getType());

        verify(categoryRepository).findById(categoryId);
    }

    @Test
    void shouldThrowExceptionWhenCategoryDoesNotExist() {
        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> categoryService.findEntityById(categoryId)
        );
    }

    @Test
    void shouldCreateCategoryWithProvidedIconAndColor() {
        CategoryDTO.Request request = new CategoryDTO.Request(
                "  Alimentação  ",
                CategoryType.EXPENSE,
                "utensils",
                "#FF0000"
        );

        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> {
                    Category saved = invocation.getArgument(0);
                    saved.setId(categoryId);
                    return saved;
                });

        CategoryDTO.Response result =
                categoryService.create(request, user);

        assertEquals(categoryId, result.getId());
        assertEquals("Alimentação", result.getName());
        assertEquals(CategoryType.EXPENSE, result.getType());
        assertEquals("utensils", result.getIcon());
        assertEquals("#FF0000", result.getColor());
        assertFalse(result.isDefault());

        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void shouldUseDefaultIconAndColorWhenValuesAreNull() {
        CategoryDTO.Request request = new CategoryDTO.Request(
                "Moradia",
                CategoryType.EXPENSE,
                null,
                null
        );

        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CategoryDTO.Response result =
                categoryService.create(request, user);

        assertEquals("tag", result.getIcon());
        assertEquals("#64748B", result.getColor());
        assertFalse(result.isDefault());
    }

    @Test
    void shouldUseDefaultIconAndColorWhenValuesAreBlank() {
        CategoryDTO.Request request = new CategoryDTO.Request(
                "Investimentos",
                CategoryType.INCOME,
                "   ",
                "   "
        );

        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CategoryDTO.Response result =
                categoryService.create(request, user);

        assertEquals("tag", result.getIcon());
        assertEquals("#64748B", result.getColor());
    }

    @Test
    void shouldCreateIncomeCategory() {
        CategoryDTO.Request request = new CategoryDTO.Request(
                "Salário",
                CategoryType.INCOME,
                "wallet",
                "#00AA00"
        );

        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CategoryDTO.Response result =
                categoryService.create(request, user);

        assertEquals(CategoryType.INCOME, result.getType());
        assertEquals("Salário", result.getName());
    }

    private Category createCategory(
            String name,
            CategoryType type,
            String icon,
            String color,
            boolean isDefault
    ) {
        return Category.builder()
                .id(categoryId)
                .user(user)
                .name(name)
                .type(type)
                .icon(icon)
                .color(color)
                .isDefault(isDefault)
                .build();
    }
}
