package uz.miramarket.miramarket.review.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.miramarket.review.dto.CreateReviewRequest;
import uz.miramarket.miramarket.review.dto.ReviewResponse;

@Service
public class ReviewService {

    public ReviewResponse create(
            Long orderId,
            CreateReviewRequest request,
            Authentication authentication
    ) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public Page<ReviewResponse> getBySeller(String userId, Pageable pageable) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }
}
