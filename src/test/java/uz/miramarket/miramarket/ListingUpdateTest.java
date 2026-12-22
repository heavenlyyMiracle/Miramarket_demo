package uz.miramarket.miramarket;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uz.miramarket.miramarket.catalog.category.entity.Category;
import uz.miramarket.miramarket.catalog.listing.controller.ListingController;
import uz.miramarket.miramarket.catalog.listing.entity.Listing;
import uz.miramarket.miramarket.catalog.listing.enums.ListingStatus;
import uz.miramarket.miramarket.catalog.listing.repository.ListingRepository;
import uz.miramarket.miramarket.catalog.listing.service.ListingService;
import uz.miramarket.miramarket.user.entity.User;

import java.math.BigInteger;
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
                .price(BigInteger.valueOf(5000)).quantity(1).status(ListingStatus.ACTIVE).build();
        when(repository.findByIdAndStatusIsNotIn(eq(1L), any())).thenReturn(Optional.of(listing));

        String url = "/api/listings/1";
        mvc.perform(put(url).principal(owner).contentType("application/json").content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(repository);

        String body = """
                {"title":" Game ","description":"%s","price":5000,"quantity":%d}
                """;
        mvc.perform(put(url).principal(owner).contentType("application/json")
                        .content(body.formatted(listing.getDescription(), 1)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(put(url).principal(owner).contentType("application/json")
                        .content(body.formatted(listing.getDescription(), 0)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.quantity").value(0))
                .andExpect(jsonPath("$.status").value("IN_MODERATION"));
    }
}
