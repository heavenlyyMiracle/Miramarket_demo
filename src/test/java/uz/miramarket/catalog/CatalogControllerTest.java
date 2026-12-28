package uz.miramarket.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uz.miramarket.catalog.category.api.AdminCategoryController;
import uz.miramarket.catalog.category.domain.Category;
import uz.miramarket.catalog.category.repository.CategoryRepository;
import uz.miramarket.catalog.category.service.CategoryService;
import uz.miramarket.catalog.game.api.AdminGameController;
import uz.miramarket.catalog.game.api.GameController;
import uz.miramarket.catalog.game.domain.Game;
import uz.miramarket.catalog.game.repository.GameRepository;
import uz.miramarket.catalog.game.service.GameImageService;
import uz.miramarket.catalog.game.service.GameService;
import uz.miramarket.common.exception.GlobalExceptionHandler;

import java.util.List;
import java.util.Optional;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CatalogControllerTest {
    private final GameRepository games = mock(GameRepository.class);
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final GameService service = new GameService(games, mock(GameImageService.class));
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new GameController(service), new AdminGameController(service),
            new AdminCategoryController(new CategoryService(categories, games)))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void publicGameLookupUsesExactActiveSlug() throws Exception {
        var game = Game.builder().id(5L).slug("dota2").name("Dota 2").active(true).build();
        when(games.findBySlugAndActiveTrue("dota2")).thenReturn(Optional.of(game));
        mvc.perform(get("/api/games/slug/dota2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.slug").value("dota2"));
        mvc.perform(get("/api/games/slug/hidden")).andExpect(status().isNotFound());
    }

    @Test
    void repeatedGameActionsKeepRequestedStatus() throws Exception {
        var game = Game.builder().id(1L).build();
        when(games.findById(1L)).thenReturn(Optional.of(game));
        for (boolean active : new boolean[]{false, false, true, true}) {
            String action = active ? "activate" : "deactivate";
            mvc.perform(post("/api/admin/game/1/" + action))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(active));
        }
    }

    @Test
    void categoryEditChangesNameAndSortOrderOnly() throws Exception {
        var category = Category.builder().id(1L).slug("items").name("Items").build();
        when(categories.findById(1L)).thenReturn(Optional.of(category));
        String json = """
                {"name":"Skins","sortOrder":7}
                """;
        mvc.perform(put("/api/admin/category/1").contentType("application/json").content(json))
                .andExpect(status().isNoContent());
        assertEquals("Skins", category.getName());
        assertEquals(7, category.getSortOrder());
        assertEquals("items", category.getSlug());
        mvc.perform(put("/api/admin/category/2").contentType("application/json").content(json))
                .andExpect(status().isNotFound());
    }

    @Test
    void repeatedDeletionKeepsCategoryInactive() throws Exception {
        var category = Category.builder().id(1L).build();
        when(categories.findById(1L)).thenReturn(Optional.of(category));
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/admin/category/delete/1")).andExpect(status().isNoContent());
            assertFalse(category.isActive());
        }
    }

    @Test
    void unknownIdsReturnNotFound() throws Exception {
        mvc.perform(get("/api/admin/game/1")).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/category/delete/1")).andExpect(status().isNotFound());
    }

    @Test
    void gamesUseOneBasedPagesAndDefaultSize() throws Exception {
        var request = PageRequest.of(0, 20);
        var game = Game.builder().id(5L).build();
        when(games.findByActiveTrueOrderByNameAscIdAsc(request))
                .thenReturn(new PageImpl<>(List.of(game), request, 21));
        mvc.perform(get("/api/games")).andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.maxPage").value(2))
                .andExpect(jsonPath("$.items[0].id").value(5));
    }

    @Test
    void invalidPageParametersReturnBadRequest() throws Exception {
        for (String query : List.of("page=0", "size=0", "size=101")) {
            mvc.perform(get("/api/games?" + query)).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(games);
    }

    @Test
    void invalidCatalogFieldsAreRejectedBeforePersistence() throws Exception {
        String json = """
                {"name":"Game","slug":"bad/slug"}
                """;
        mvc.perform(multipart("/api/admin/game/create")
                        .file(new MockMultipartFile("gameRequest", "", "application/json", json.getBytes(UTF_8)))
                        .file("gameImage", new byte[]{1}))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/category/create").contentType("application/json")
                        .content("""
                                {"gameId":1,"name":"%s","slug":"items"}
                                """.formatted("a".repeat(101))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(games, categories);
    }
}
