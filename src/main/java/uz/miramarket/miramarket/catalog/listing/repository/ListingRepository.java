package uz.miramarket.miramarket.catalog.listing.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import uz.miramarket.miramarket.catalog.listing.entity.Listing;
import uz.miramarket.miramarket.catalog.listing.enums.ListingStatus;
import uz.miramarket.miramarket.user.entity.User;

import java.util.List;
import java.util.Optional;

public interface ListingRepository extends JpaRepository<Listing, Long> {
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
}
