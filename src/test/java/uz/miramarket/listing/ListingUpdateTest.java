package uz.miramarket.listing;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uz.miramarket.catalog.category.domain.Category;
import uz.miramarket.listing.api.ListingController;
import uz.miramarket.listing.domain.Listing;
import uz.miramarket.listing.domain.ListingStatus;
import uz.miramarket.listing.repository.ListingRepository;
import uz.miramarket.listing.service.ListingService;
import uz.miramarket.user.domain.User;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ListingUpdateTest {
    @Test
    void onlyCompleteChangesRequireModeration() throws Exception {
        var repository = mock(ListingRepository.class);
        var service = new ListingService(repository, null, null, null);
        var mvc = MockMvcBuilders.standaloneSetup(new ListingController(service)).build();
        var owner = mock(Authentication.class);
        when(owner.getName()).thenReturn("seller");
        var listing = Listing.builder().id(1L).title("Game").description("a".repeat(100))
                .seller(User.builder().username("seller").build())
                .category(mock(Category.class, RETURNS_DEEP_STUBS))
                .price(BigDecimal.valueOf(5000)).quantity(1).status(ListingStatus.ACTIVE).build();
        when(repository.findByIdAndStatusIsNotIn(eq(1L), any())).thenReturn(Optional.of(listing));

        String url = "/api/listings/1";
        mvc.perform(put(url).principal(owner).contentType("application/json").content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(repository);

        String body = """
                {"title":" Game ","description":"%s","price":%s,"quantity":%d}
                """;
        mvc.perform(put(url).principal(owner).contentType("application/json")
                        .content(body.formatted(listing.getDescription(), "5000.123", 1)))
                .andExpect(status().isBadRequest());
        mvc.perform(put(url).principal(owner).contentType("application/json")
                        .content(body.formatted(listing.getDescription(), "5000.00", 1)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(put(url).principal(owner).contentType("application/json")
                        .content(body.formatted(listing.getDescription(), "5000.25", 0)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.quantity").value(0))
                .andExpect(jsonPath("$.price").value(5000.25))
                .andExpect(jsonPath("$.status").value("IN_MODERATION"));
    }
}
