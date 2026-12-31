package uz.miramarket.review.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.miramarket.review.api.SellerRatingResponse;
import uz.miramarket.review.domain.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @EntityGraph(attributePaths = {"seller"})
    Page<Review> findBySellerId(String sellerId, Pageable pageable);


    boolean existsByOrderId(Long orderId);


    @Query("""
    SELECT COALESCE(AVG(r.rating), 0.0), COUNT(r)
    FROM Review r
    WHERE r.seller.id = :sellerId
    """)
    SellerRatingResponse getSellerRating(@Param("sellerId") String sellerId);
}
