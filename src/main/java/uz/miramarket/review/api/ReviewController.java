package uz.miramarket.review.api;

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
import uz.miramarket.review.service.ReviewService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/orders/{orderId}/review")
    public ResponseEntity<ReviewResponse> create(
            @PathVariable Long orderId,
            @Valid @RequestBody CreateReviewRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                reviewService.create(orderId, request, authentication)
        );
    }

    @GetMapping("/users/{userId}/rating")
    public SellerRatingResponse getRating(@PathVariable String userId) {
        return reviewService.getSellerRating(userId);
    }

    @GetMapping("/users/{userId}/reviews")
    public ResponseEntity<PageResponse<ReviewResponse>> getBySeller(
            @PathVariable String userId,
            @RequestParam(required = false) @Min(1) @Max(5) Integer rating,
            @RequestParam(defaultValue = "false") boolean withText,
            @RequestParam(defaultValue = "false") boolean oldestFirst,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        var sort = Sort.by(oldestFirst ? Sort.Direction.ASC : Sort.Direction.DESC, "id");
        var reviews = reviewService.getBySeller(userId, rating, withText, PageRequest.of(page - 1, size, sort));
        return ResponseEntity.ok(PageResponse.from(reviews));
    }
}
