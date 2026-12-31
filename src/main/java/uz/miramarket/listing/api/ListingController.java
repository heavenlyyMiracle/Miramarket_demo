package uz.miramarket.listing.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.common.api.PageResponse;
import uz.miramarket.listing.domain.ListingStatus;
import uz.miramarket.listing.service.ListingService;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;

    public enum FeedOrder { NEWEST, PRICE_ASC, PRICE_DESC }

    @GetMapping("/feed")
    public PageResponse<FeedItem> feed(
            @RequestParam(defaultValue = "NEWEST") FeedOrder order,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        Sort newest = Sort.by(Sort.Direction.DESC, "id");
        Sort sort = switch (order) {
            case NEWEST -> newest;
            case PRICE_ASC -> Sort.by("price").and(newest);
            case PRICE_DESC -> Sort.by(Sort.Direction.DESC, "price").and(newest);
        };
        return PageResponse.from(listingService.getFeed(PageRequest.of(page - 1, size, sort)));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ListingResponse>> getByCategory(
            @RequestParam Long categoryId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(
                PageResponse.from(listingService.getByCategory(categoryId, PageRequest.of(page - 1, size), ListingStatus.ACTIVE))
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(listingService.getById(id, ListingStatus.ACTIVE));
    }

    @GetMapping("/seller")
    public SellerPage getSellerPage(
            @RequestParam String username,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return listingService.getSellerPage(username, PageRequest.of(page - 1, size));
    }

    @GetMapping("/mine")
    public ResponseEntity<PageResponse<ListingResponse>> getMine(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                PageResponse.from(listingService.getMine(PageRequest.of(page - 1, size), authentication))
        );
    }

    @PostMapping("/{gameSlug}/{categorySlug}")
    public ResponseEntity<ListingResponse> create(
            @Valid @ModelAttribute ListingCreateRequest request,
            @PathVariable String gameSlug,
            @PathVariable String categorySlug,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                listingService.create(request, gameSlug, categorySlug, authentication)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ListingResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ListingUpdateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(listingService.update(id, request, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ListingResponse> delete(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(listingService.delete(id, authentication));
    }
}
