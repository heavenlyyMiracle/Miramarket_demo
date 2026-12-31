package uz.miramarket.listing;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.catalog.category.domain.Category;
import uz.miramarket.catalog.game.domain.Game;
import uz.miramarket.listing.domain.Listing;
import uz.miramarket.listing.domain.ListingStatus;
import uz.miramarket.listing.repository.ListingRepository;
import uz.miramarket.user.domain.Status;
import uz.miramarket.user.domain.User;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ListingFeedTest {
    @Test
    void feedShowsOnlyAvailableItemsAndOnePhoto(@Autowired EntityManager em, @Autowired ListingRepository repository) {
        String key = UUID.randomUUID().toString();
        var seller = User.builder().username(key).email(key + "@example.org").build();
        var game = Game.builder().name("Game").slug(key).build();
        var category = Category.builder().name("Items").slug("items").game(game).build();
        em.persist(seller);
        em.persist(game);
        em.persist(category);
        var page = PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "id"));
        long before = repository.findFeed(page).getTotalElements();
        var item = Listing.builder().seller(seller).category(category).title("Test").description("Test")
                .quantity(1).commissionRate(BigDecimal.TEN).price(BigDecimal.TEN).status(ListingStatus.ACTIVE).build();
        item.getImages().add("first");
        item.getImages().add("second");
        em.persist(item);
        var feed = repository.findFeed(page);
        assertEquals(before + 1, feed.getTotalElements());
        assertEquals("first", feed.getContent().getFirst().image());
        assertEquals(key, feed.getContent().getFirst().gameSlug());
        assertNull(feed.getContent().getFirst().rating());
        item.getImages().clear();
        assertNull(repository.findFeed(page).getContent().getFirst().image());
        seller.setStatus(Status.BLOCKED);
        assertEquals(before, repository.findFeed(page).getTotalElements());
        seller.setStatus(Status.ACTIVE);
        item.setQuantity(0);
        assertEquals(before, repository.findFeed(page).getTotalElements());
        item.setQuantity(1);
        game.setActive(false);
        assertEquals(before, repository.findFeed(page).getTotalElements());
    }
}
