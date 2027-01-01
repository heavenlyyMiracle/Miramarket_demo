package uz.miramarket.review.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.miramarket.review.api.SellerRatingResponse;
import uz.miramarket.review.domain.Review;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @EntityGraph(attributePaths = {"author", "order.listing.category.game"})
    @Query("""
            select r from Review r where r.seller.id = :sellerId
              and (:rating is null or r.rating = :rating)
              and (:withText = false or length(trim(r.text)) > 0)
            """)
    Page<Review> findForSeller(String sellerId, Integer rating, boolean withText, Pageable pageable);

    boolean existsByOrderId(Long orderId);

    List<Review> findByOrderIdIn(List<Long> orderIds);


    @Query("""
    SELECT new uz.miramarket.review.api.SellerRatingResponse(COALESCE(AVG(r.rating), 0.0), COUNT(r))
    FROM Review r
    WHERE r.seller.id = :sellerId
    """)
    SellerRatingResponse getSellerRating(@Param("sellerId") String sellerId);


    @Query("""
    select r.rating from Review r where r.order.id = :id
""")
    Optional<Integer> findRatingByOrderId(Long id);


}
