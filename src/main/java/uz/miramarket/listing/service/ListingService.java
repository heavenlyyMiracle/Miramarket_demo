package uz.miramarket.listing.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.catalog.category.domain.Category;
import uz.miramarket.catalog.category.exception.CategoryNotFoundException;
import uz.miramarket.catalog.category.repository.CategoryRepository;
import uz.miramarket.common.api.PageResponse;
import uz.miramarket.common.exception.ListingConflictException;
import uz.miramarket.listing.api.FeedItem;
import uz.miramarket.listing.api.ListingCreateRequest;
import uz.miramarket.listing.api.ListingResponse;
import uz.miramarket.listing.api.ListingUpdateRequest;
import uz.miramarket.listing.api.SellerPage;
import uz.miramarket.listing.domain.Listing;
import uz.miramarket.listing.domain.ListingStatus;
import uz.miramarket.listing.exception.ListingForbiddenException;
import uz.miramarket.listing.exception.ListingModerationException;
import uz.miramarket.listing.exception.ListingNotFoundException;
import uz.miramarket.listing.repository.ListingRepository;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.service.UserService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ListingService {

    private final ListingRepository listingRepository;
    private final UserService userService;
    private final CategoryRepository categoryRepository;
    private final ListingImageService listingImageService;

    @Value("${marketplace.tax}")
    private BigDecimal commissionRate;

    @Transactional(readOnly = true)
    public Page<FeedItem> getFeed(Pageable pageable) {
        return listingRepository.findFeed(pageable);
    }

    @Transactional(readOnly = true)
    public Page<ListingResponse> getByCategory(Long categoryId, Pageable pageable, ListingStatus listingStatus) {

        Page<Listing> allByCategoryIdAndStatus = listingRepository.findAllByCategoryIdAndStatus(categoryId, listingStatus, pageable);

        return allByCategoryIdAndStatus.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ListingResponse getById(Long id, ListingStatus listingStatus) {

        Optional<Listing> optional =listingRepository.findByIdAndStatus(id, listingStatus);

        Listing listing = optional.orElseThrow(() -> new ListingNotFoundException("Listing with id " + id + " not found"));
        return toResponse(listing);
    }

    @Transactional(readOnly = true)
    public SellerPage getSellerPage(String username, Pageable pageable) {
        User seller = userService.getActiveSeller(username);
        String avatar = seller.getAvatar() == null ? null : "/api/avatars/" + seller.getAvatar();
        Page<ListingResponse> items = listingRepository
                .findVisibleBySeller(seller, ListingStatus.ACTIVE, pageable)
                .map(this::toResponse);
        return new SellerPage(seller.getId(), seller.getUsername(), avatar, seller.getCreatedAt(), PageResponse.from(items));
    }

    @Transactional(readOnly = true)
    public Page<ListingResponse> getMine(Pageable pageable, Authentication authentication) {
        String name = authentication.getName();
        User user = userService.getByUsername(name);

        List<ListingStatus> statuses = List.of( ListingStatus.BLOCKED, ListingStatus.DELETED);

        Page<Listing> listings = listingRepository.findAllBySellerAndStatusIsNotIn(user, statuses , pageable);

        return listings.map(this::toResponse);
    }

    @Transactional
    public ListingResponse create(
            ListingCreateRequest request,
            String gameSlug,
            String categorySlug,
            Authentication authentication
    ) {

        Category category = categoryRepository
                .findByGame_SlugAndSlugAndGame_ActiveTrueAndActiveTrue(gameSlug, categorySlug)
                .orElseThrow(() -> new CategoryNotFoundException("CATEGORY_NOT_FOUND"));
        User seller = userService.getByUsername(authentication.getName());

        Listing listing = Listing.builder()
                .seller(seller)
                .category(category)
                .title(request.title())
                .description(request.description())
                .price(request.price())
                .quantity(request.quantity())
                .images(listingImageService.saveAll(request.images()))
                .commissionRate(commissionRate)
                .build();

        return toResponse(listingRepository.save(listing));
    }

    private ListingResponse toResponse(Listing listing) {
        User seller = listing.getSeller();
        return new ListingResponse(
                listing.getId(),
                seller.getId(),
                seller.getUsername(),
                listing.getCategory().getId(),
                listing.getCategory().getGame().getSlug(),
                listing.getCategory().getSlug(),
                listing.getTitle(),
                listing.getSlug(),
                listing.getDescription(),
                listing.getPrice(),
                listing.getQuantity(),
                listing.getImages(),
                listing.getStatus(),
                listing.getCreatedAt()
        );
    }

    @Transactional
    public ListingResponse update(Long id, ListingUpdateRequest request, Authentication authentication) {

        List<ListingStatus> statuses = List.of( ListingStatus.BLOCKED, ListingStatus.REJECTED, ListingStatus.DELETED );

        Optional<Listing> optional = listingRepository.findByIdAndStatusIsNotIn(id, statuses);

        Listing listing = optional.orElseThrow(() -> new ListingNotFoundException("Listing " + id + " not found"));


        if (!isOwner(authentication, listing)) {
            throw new ListingForbiddenException("LISTING_FORBIDDEN");
        }

        if (listing.getTitle().strip().equals(request.title())
                && listing.getDescription().strip().equals(request.description())
                && listing.getPrice().compareTo(request.price()) == 0
                && listing.getQuantity() == request.quantity()) {
            return toResponse(listing);
        }

        listing.setTitle(request.title());
        listing.setDescription(request.description());
        listing.setPrice(request.price());
        listing.setQuantity(request.quantity());

        listing.setStatus(ListingStatus.IN_MODERATION);

        return toResponse(listing);
    }

    @Transactional
    public ListingResponse delete(Long id, Authentication authentication) {

        Listing listing = listingRepository.findById(id).orElseThrow(() -> new ListingNotFoundException("Listing " + id + " not found"));


        boolean isOwner = isOwner(authentication, listing);
        boolean isAdmin = isAdmin(authentication);

        if( !(isOwner || isAdmin) ) throw new ListingForbiddenException("LISTING_FORBIDDEN");

        listing.setStatus(ListingStatus.DELETED);

        return toResponse(listing);
    }

    @Transactional(readOnly = true)
    public Page<ListingResponse> getByStatus(ListingStatus status, Pageable pageable) {

        Page<Listing> allByStatus = listingRepository.findAllByStatus(status, pageable);

        return allByStatus.map(this::toResponse);
    }


    private boolean isOwner(Authentication authentication, Listing listing) {
        return authentication.getName().equals(listing.getSeller().getUsername());
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(auth -> Objects.equals(auth.getAuthority(), "ROLE_ADMIN"));
    }

    @Transactional
    public ListingResponse approve(Long id) {
        Listing listing = listingRepository.findById(id).orElseThrow(() -> new ListingNotFoundException("Listing " + id + " not found"));

        if (!listing.getStatus().equals(ListingStatus.IN_MODERATION)) {
            throw new ListingModerationException("Listing " + listing.getId() + " is not in MODERATION");
        }

        listing.setStatus(ListingStatus.ACTIVE);
        return toResponse(listing);
    }

    @Transactional
    public ListingResponse reject(Long id) {
        Listing listing = listingRepository.findById(id).orElseThrow(() -> new ListingNotFoundException("Listing " + id + " not found"));

        if (!listing.getStatus().equals(ListingStatus.IN_MODERATION)) {
            throw new ListingModerationException("Listing " + listing.getId() + " is not in MODERATION");
        }

        listing.setStatus(ListingStatus.REJECTED);
        return toResponse(listing);
    }


    public void decreaseQuantity(Listing listing, int quantity) {
        int updated = listingRepository.decreaseQuantity(listing.getId(), quantity , listing.getVersion());

        if (updated == 0) {
            throw new ListingConflictException("Listing has changed or is no longer available");
        }
    }

    @Transactional
    public void restoreQuantity(Long listingId, int quantity) {
        int updated  = listingRepository.restoreQuantity(listingId, quantity);
        if (updated == 0) {
            throw new ListingNotFoundException("Listing not found");
        }
    }


}
