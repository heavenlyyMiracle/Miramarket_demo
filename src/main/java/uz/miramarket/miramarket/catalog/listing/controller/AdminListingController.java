package uz.miramarket.miramarket.catalog.listing.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.miramarket.catalog.listing.dto.ListingResponse;
import uz.miramarket.miramarket.catalog.listing.enums.ListingStatus;
import uz.miramarket.miramarket.catalog.listing.service.ListingService;
import uz.miramarket.miramarket.common.dto.PageResponse;

@RestController
@RequestMapping("/api/admin/listings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminListingController {

    private final ListingService listingService;

    @GetMapping
    public ResponseEntity<PageResponse<ListingResponse>> getByStatus(
            @RequestParam ListingStatus status,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(
                PageResponse.from(listingService.getByStatus(status, PageRequest.of(page - 1, size)))
        );
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<ListingResponse> approve(@PathVariable Long id) {
        return ResponseEntity.ok(listingService.approve(id));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ListingResponse> reject(@PathVariable Long id) {
        return ResponseEntity.ok(listingService.reject(id));
    }
}
