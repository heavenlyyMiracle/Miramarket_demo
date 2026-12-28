package uz.miramarket.listing;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uz.miramarket.common.exception.GlobalExceptionHandler;
import uz.miramarket.listing.api.ListingController;
import uz.miramarket.listing.domain.ListingStatus;
import uz.miramarket.listing.repository.ListingRepository;
import uz.miramarket.listing.service.ListingService;
import uz.miramarket.user.domain.Status;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.repository.UserRepository;
import uz.miramarket.user.service.UserService;

import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SellerPageTest {
    @Test
    void onlyActiveSellerAndPublicFields() throws Exception {
        var users = mock(UserRepository.class);
        var listings = mock(ListingRepository.class);
        var service = new ListingService(listings, new UserService(users, null, listings), null, null);
        var mvc = MockMvcBuilders.standaloneSetup(new ListingController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        var seller = User.builder().username("tester").email("private@example.org").status(Status.ACTIVE).build();
        when(users.findByUsername("tester")).thenReturn(Optional.of(seller));
        when(listings.findVisibleBySeller(seller, ListingStatus.ACTIVE, PageRequest.of(0, 20)))
                .thenReturn(Page.empty(PageRequest.of(0, 20)));
        mvc.perform(get("/api/listings/seller?username=tester"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("tester"))
                .andExpect(jsonPath("$.email").doesNotExist()).andExpect(jsonPath("$.listings.items").isArray());
        seller.setStatus(Status.BLOCKED);
        mvc.perform(get("/api/listings/seller?username=tester")).andExpect(status().isNotFound());
    }
}
