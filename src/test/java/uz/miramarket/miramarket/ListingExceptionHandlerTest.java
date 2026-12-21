package uz.miramarket.miramarket;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uz.miramarket.miramarket.catalog.listing.controller.AdminListingController;
import uz.miramarket.miramarket.catalog.listing.controller.ListingController;
import uz.miramarket.miramarket.catalog.listing.enums.ListingStatus;
import uz.miramarket.miramarket.catalog.listing.service.ListingService;
import uz.miramarket.miramarket.common.exception.exceptions.ListingForbiddenException;
import uz.miramarket.miramarket.common.exception.exceptions.ListingModerationException;
import uz.miramarket.miramarket.common.exception.exceptions.ListingNotFoundException;
import uz.miramarket.miramarket.common.exception.handler.GlobalExceptionHandler;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ListingExceptionHandlerTest {
    private final ListingService service = mock(ListingService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new ListingController(service), new AdminListingController(service))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void missingListing() throws Exception {
        when(service.getById(7L, ListingStatus.ACTIVE)).thenThrow(new ListingNotFoundException("Missing"));
        assertError(get("/api/listings/7"), 404, "Missing");
    }

    @Test
    void forbiddenDeletion() throws Exception {
        when(service.delete(eq(7L), any())).thenThrow(new ListingForbiddenException("LISTING_FORBIDDEN"));
        assertError(delete("/api/listings/7"), 403, "LISTING_FORBIDDEN");
    }

    @Test
    void invalidModerationStatus() throws Exception {
        when(service.approve(7L)).thenThrow(new ListingModerationException("Already approved"));
        assertError(post("/api/admin/listings/7/approve"), 409, "Already approved");
    }

    private void assertError(RequestBuilder request, int code, String message) throws Exception {
        mvc.perform(request)
                .andExpect(status().is(code))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(result -> jsonPath("$.requestURI").value(result.getRequest().getRequestURI()).match(result));
    }
}
