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
    private List<String> images = new ArrayList<>();


    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;












}
