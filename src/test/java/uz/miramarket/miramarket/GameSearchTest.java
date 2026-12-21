package uz.miramarket.miramarket;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.miramarket.catalog.game.controller.GameController;
import uz.miramarket.miramarket.catalog.game.entity.Game;
import uz.miramarket.miramarket.catalog.game.repository.GameRepository;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Transactional
class GameSearchTest {
    @Autowired GameRepository games;
    @Autowired GameController controller;

    @Test
    void searchesActiveGamesByLiteralSubstringAndPaginates() {
        String key = UUID.randomUUID().toString();
        String part = "Test_%" + key;
        save("B " + part, true);
        save("A " + part, true);
        save("C " + part, false);
        save("D TestXY" + key, true);

        var result = controller.search("  test_%" + key + "  ", 2, 1).getBody();
        assertNotNull(result);
        assertEquals(2, result.page());
        assertEquals(2, result.maxPage());
        assertEquals("B " + part, result.items().getFirst().name());
    }

    private void save(String name, boolean active) {
        games.save(Game.builder().name(name).slug(UUID.randomUUID().toString()).active(active).build());
    }
}
