package uz.miramarket.listing.repository;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.data.jpa.repository.EntityGraph;
import uz.miramarket.listing.domain.ListingStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.miramarket.listing.api.FeedItem;
import uz.miramarket.listing.domain.Listing;
import uz.miramarket.user.domain.User;

import java.util.List;
import java.util.Optional;

public interface ListingRepository extends JpaRepository<Listing, Long> {
    @Query("""
            select new uz.miramarket.listing.api.FeedItem(
                l.id, l.title, l.slug, l.price, photo, g.name, g.slug, g.imageUrl, c.slug,
                s.username, s.avatar, (select avg(r.rating) from Review r where r.seller = s))
            from Listing l join l.category c join c.game g join l.seller s
            left join l.images photo on index(photo) = 0
            where l.status = ACTIVE and l.quantity > 0 and s.status = ACTIVE
              and c.active = true and g.active = true
            """)
    Page<FeedItem> findFeed(Pageable pageable);

    Page<Listing> findAllByCategoryIdAndStatus(Long categoryId, ListingStatus status, Pageable pageable);

    Optional<Listing> findByIdAndStatus(Long id, ListingStatus status);

    @Query("""
            select l from Listing l
            where l.seller = :seller and l.status = :status
              and l.category.active = true and l.category.game.active = true
            order by l.createdAt desc, l.id desc
            """)
    Page<Listing> findVisibleBySeller(User seller, ListingStatus status, Pageable pageable);


    Page<Listing> findAllByStatus(ListingStatus status, Pageable pageable);


    Page<Listing> findAllBySellerAndStatusIsNotIn(User seller, List<ListingStatus> statuses,  Pageable pageable);

    Optional<Listing> findByIdAndStatusIsNotIn(Long id, List<ListingStatus> statuses);





    @Modifying
    @Query("""

UPDATE Listing l
SET l.version = l.version + 1,
l.quantity = l.quantity - :quantity,
l.status = CASE
WHEN l.quantity = :quantity THEN uz.miramarket.listing.domain.ListingStatus.OUT_OF_STOCK
ELSE l.status
END
WHERE l.id = :listingId
AND l.status = ACTIVE
AND l.version = :version
AND l.quantity >= :quantity
""")
    int decreaseQuantity(
            @Param("listingId") Long listingId,
            @Param("quantity") int quantity,
            @Param("version") Long version
    );


    @EntityGraph(attributePaths = {"seller"})
    Optional<Listing> findById(Long id);


    @Query("""
        UPDATE Listing l
        SET l.version = l.version + 1,
            l.quantity = l.quantity + :quantity,
            l.status = case when l.status = uz.miramarket.listing.domain.ListingStatus.OUT_OF_STOCK  then uz.miramarket.listing.domain.ListingStatus.ACTIVE else l.status end
        WHERE l.id = :listingId
    """)
    @Modifying
    int restoreQuantity(
            @Param("listingId") Long listingId,
            @Param("quantity") int quantity
    );



}
