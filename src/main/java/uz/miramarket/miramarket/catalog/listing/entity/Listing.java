package uz.miramarket.miramarket.catalog.listing.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import uz.miramarket.miramarket.catalog.category.entity.Category;
import uz.miramarket.miramarket.catalog.listing.enums.ListingStatus;
import uz.miramarket.miramarket.user.entity.User;

import java.math.BigInteger;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "listings")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Listing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Version
    private Integer version;

    @Column(nullable = false, length = 150)
    private String title;

    @Setter(AccessLevel.NONE)
    @Column(length = ListingSlug.MAX_LENGTH)
    private String slug;

    @PrePersist
    void initializeSlug() {
        slug = ListingSlug.fromTitle(title);
    }

    public String getSlug() {
        return slug == null ? ListingSlug.fromTitle(title) : slug;
    }

    public void setTitle(String title) {
        // Preserve the original URL of listings created before the slug column existed.
        if (id != null && slug == null && this.title != null) initializeSlug();
        this.title = title;
    }

    @Column(nullable = false, length = 5000)
    private String description;

    @Column(nullable = false)
    private int quantity;


    @Column(nullable = false)
    private BigInteger price;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ListingStatus status = ListingStatus.IN_MODERATION;

    @ElementCollection
    @CollectionTable(
            name = "listing_images",
            joinColumns = @JoinColumn(name = "listing_id")
    )
    @OrderColumn(name = "position")
    @Column(name = "image_url", nullable = false)
    @Builder.Default
    private List<String> images = new ArrayList<>();


    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;












}
