package uz.miramarket.miramarket;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import uz.miramarket.miramarket.common.dto.PageResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageResponseTest {

    @Test
    void convertsPartialLastPageToOneBasedNumbering() {
        var page = new PageImpl<>(List.of("item"), PageRequest.of(2, 20), 41);
        assertEquals(new PageResponse<>(List.of("item"), 3, 3), PageResponse.from(page));
    }

    @Test
    void keepsRequestedFirstPageWhenThereAreNoResults() {
        var page = Page.empty(PageRequest.of(0, 20));
        assertEquals(new PageResponse<>(List.of(), 1, 0), PageResponse.from(page));
    }
}
