package uz.miramarket.review.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.common.exception.OrderStatusConflictException;
import uz.miramarket.common.exception.ReviewAlreadyExistsException;
import uz.miramarket.common.exception.ReviewForbiddenException;
import uz.miramarket.order.domain.Order;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.order.service.OrderService;
import uz.miramarket.review.api.CreateReviewRequest;
import uz.miramarket.review.api.ReviewResponse;
import uz.miramarket.review.api.SellerRatingResponse;
import uz.miramarket.review.domain.Review;
import uz.miramarket.review.repository.ReviewRepository;
import uz.miramarket.user.domain.User;

@Service
public class ReviewService {

    private final OrderService orderService;
    private final ReviewRepository reviewRepository;

    public ReviewService(OrderService orderService, ReviewRepository reviewRepository) {
        this.orderService = orderService;
        this.reviewRepository = reviewRepository;
    }

    @Transactional
    public ReviewResponse create(
            Long orderId,
            CreateReviewRequest request,
            Authentication authentication
    ) {


        Order order = orderService.getById(orderId);

        String buyerUsername = authentication.getName();

        User buyer = order.getBuyer();

        if (!buyerUsername.equals(buyer.getUsername())) {
            throw new ReviewForbiddenException("Forbidden");
        }

        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new OrderStatusConflictException("Only completed orders can be reviewed");
        }

        boolean existsByOrderId = reviewRepository.existsByOrderId(orderId);

        if (existsByOrderId) {
            throw new ReviewAlreadyExistsException("Review already exists for this order");
        }

        Review review = Review.builder()
                .order(order)
                .author(buyer)
                .seller(order.getSeller())
                .rating(request.rating())
                .text(request.text())
                .build();

        return toResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getBySeller(String userId, Pageable pageable) {

        Page<Review> reviews = reviewRepository.findBySellerId(userId, pageable);

        return reviews.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public SellerRatingResponse getSellerRating(String sellerId) {
        return reviewRepository.getSellerRating(sellerId);
    }


    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getAuthor().getId(),
                review.getAuthor().getUsername(),
                review.getSeller().getId(),
                review.getRating(),
                review.getText(),
                review.getCreatedAt()
        );
    }


}
