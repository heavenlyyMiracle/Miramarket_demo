package uz.miramarket.miramarket.review.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.miramarket.common.dto.PageResponse;
import uz.miramarket.miramarket.review.dto.CreateReviewRequest;
import uz.miramarket.miramarket.review.dto.ReviewResponse;
import uz.miramarket.miramarket.review.service.ReviewService;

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

    @GetMapping("/users/{userId}/reviews")
    public ResponseEntity<PageResponse<ReviewResponse>> getBySeller(
            @PathVariable String userId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(
                PageResponse.from(reviewService.getBySeller(userId, PageRequest.of(page - 1, size)))
        );
    }
}
