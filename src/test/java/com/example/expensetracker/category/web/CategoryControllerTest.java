package com.example.expensetracker.category.web;

import com.example.expensetracker.category.Category;
import com.example.expensetracker.category.CategoryInUseException;
import com.example.expensetracker.category.CategoryNotFoundException;
import com.example.expensetracker.category.CategoryService;
import com.example.expensetracker.category.CategoryType;
import com.example.expensetracker.category.DuplicateCategoryNameException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import(CategoryMapper.class)
class CategoryControllerTest {

    private static final String FOOD_JSON = """
            {"name": "Food", "type": "VARIABLE"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void create_shouldReturn201WithLocation_whenCategoryIsCreated() throws Exception {
        Category food = new Category("Food", CategoryType.VARIABLE);
        when(categoryService.create("Food", CategoryType.VARIABLE)).thenReturn(food);

        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(FOOD_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/categories/" + food.getId()))
                .andExpect(content().json(categoryJson(food), JsonCompareMode.STRICT));
    }

    @Test
    void create_shouldReturn409_whenNameAlreadyExists() throws Exception {
        when(categoryService.create("Food", CategoryType.VARIABLE))
                .thenThrow(new DuplicateCategoryNameException("Food"));

        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(FOOD_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("category with name 'Food' already exists"));
    }

    @Test
    void create_shouldReturn400WithInvalidField_whenNameIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "  ", "type": "VARIABLE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));
        verifyNoInteractions(categoryService);
    }

    @Test
    void create_shouldReturn400WithInvalidField_whenNameIsTooLong() throws Exception {
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "%s", "type": "VARIABLE"}
                                """.formatted("a".repeat(51))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value("size must be between 0 and 50"));
    }

    @Test
    void create_shouldReturn400WithInvalidField_whenTypeIsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Food"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("type"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be null"));
    }

    @Test
    void create_shouldReturn400ProblemDetail_whenTypeIsUnknown() throws Exception {
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Food", "type": "UNKNOWN"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(categoryService);
    }

    @Test
    void findAll_shouldReturnAllCategories() throws Exception {
        Category food = new Category("Food", CategoryType.VARIABLE);
        Category rent = new Category("Rent", CategoryType.FIXED);
        when(categoryService.findAll()).thenReturn(List.of(food, rent));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(content().json(
                        "[" + categoryJson(food) + "," + categoryJson(rent) + "]", JsonCompareMode.STRICT));
    }

    @Test
    void findAll_shouldReturnEmptyArray_whenThereAreNoCategories() throws Exception {
        when(categoryService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @Test
    void findById_shouldReturnCategory_whenItExists() throws Exception {
        Category food = new Category("Food", CategoryType.VARIABLE);
        when(categoryService.findById(food.getId())).thenReturn(food);

        mockMvc.perform(get("/api/v1/categories/{id}", food.getId()))
                .andExpect(status().isOk())
                .andExpect(content().json(categoryJson(food), JsonCompareMode.STRICT));
    }

    @Test
    void findById_shouldReturn404_whenCategoryDoesNotExist() throws Exception {
        UUID id = UUID.randomUUID();
        when(categoryService.findById(id)).thenThrow(new CategoryNotFoundException(id));

        mockMvc.perform(get("/api/v1/categories/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("category with id '" + id + "' not found"));
    }

    @Test
    void findById_shouldReturn400_whenIdIsNotUuid() throws Exception {
        mockMvc.perform(get("/api/v1/categories/{id}", "not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_shouldReturnUpdatedCategory() throws Exception {
        Category category = new Category("Food", CategoryType.VARIABLE);
        category.update("Rent", CategoryType.FIXED);
        when(categoryService.update(category.getId(), "Rent", CategoryType.FIXED)).thenReturn(category);

        mockMvc.perform(put("/api/v1/categories/{id}", category.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Rent", "type": "FIXED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().json(categoryJson(category), JsonCompareMode.STRICT));
    }

    @Test
    void update_shouldReturn400WithInvalidField_whenNameIsBlank() throws Exception {
        mockMvc.perform(put("/api/v1/categories/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "type": "VARIABLE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));
        verifyNoInteractions(categoryService);
    }

    @Test
    void update_shouldReturn404_whenCategoryDoesNotExist() throws Exception {
        UUID id = UUID.randomUUID();
        when(categoryService.update(id, "Food", CategoryType.VARIABLE)).thenThrow(new CategoryNotFoundException(id));

        mockMvc.perform(put("/api/v1/categories/{id}", id).contentType(MediaType.APPLICATION_JSON).content(FOOD_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_shouldReturn409_whenNameBelongsToAnotherCategory() throws Exception {
        UUID id = UUID.randomUUID();
        when(categoryService.update(id, "Food", CategoryType.VARIABLE))
                .thenThrow(new DuplicateCategoryNameException("Food"));

        mockMvc.perform(put("/api/v1/categories/{id}", id).contentType(MediaType.APPLICATION_JSON).content(FOOD_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void delete_shouldReturn204_whenCategoryIsDeleted() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/categories/{id}", id))
                .andExpect(status().isNoContent());

        verify(categoryService).delete(id);
    }

    @Test
    void delete_shouldReturn404_whenCategoryDoesNotExist() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new CategoryNotFoundException(id)).when(categoryService).delete(id);

        mockMvc.perform(delete("/api/v1/categories/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_shouldReturn409_whenCategoryIsInUse() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new CategoryInUseException(id)).when(categoryService).delete(id);

        mockMvc.perform(delete("/api/v1/categories/{id}", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("category with id '" + id + "' is used by expenses"));
    }

    private static String categoryJson(Category category) {
        return """
                {"id": "%s", "name": "%s", "type": "%s"}
                """.formatted(category.getId(), category.getName(), category.getType());
    }
}
