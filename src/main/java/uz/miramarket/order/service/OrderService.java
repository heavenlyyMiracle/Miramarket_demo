package uz.miramarket.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.chat.domain.Chat;
import uz.miramarket.chat.service.ChatService;
import uz.miramarket.common.exception.ChatCreationConflictException;
import uz.miramarket.common.exception.ListingConflictException;
import uz.miramarket.common.exception.SelfPurchaseException;
import uz.miramarket.listing.api.ListingResponse;
import uz.miramarket.listing.domain.Listing;
import uz.miramarket.listing.domain.ListingStatus;
import uz.miramarket.listing.exception.ListingForbiddenException;
import uz.miramarket.listing.exception.ListingNotFoundException;
import uz.miramarket.listing.repository.ListingRepository;
import uz.miramarket.listing.service.ListingService;
import uz.miramarket.order.api.*;
import uz.miramarket.order.domain.Order;
import uz.miramarket.order.repository.OrderRepository;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.service.UserService;
import uz.miramarket.wallet.domain.Wallet;
import uz.miramarket.wallet.service.WalletService;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final ChatService chatService;
    private final ListingService listingService;
    private final ListingRepository listingRepository;
    private final UserService userService;
    private final WalletService walletService;
    private final OrderRepository orderRepository;
    private final FrozenMoneyService frozenMoneyService;

    @Value("${marketplace.tax}")
    private BigDecimal commissionRate;

    @Retryable(
            includes = ChatCreationConflictException.class,
            maxRetries = 1,
            delay = 0
    )
    @Transactional
    public CreateOrderResponse create(CreateOrderRequest request, Authentication authentication) {

        Listing listing = listingRepository.findById(request.listingId()).orElseThrow(() -> new ListingNotFoundException("listing not found"));


        User buyer = userService.getByUsername(authentication.getName());
        User seller = listing.getSeller();

        if (buyer.getId().equals(seller.getId())) {
            throw new SelfPurchaseException("You cannot purchase your own listing");
        }

        if (!listing.getStatus().equals(ListingStatus.ACTIVE)) {
            throw new ListingForbiddenException("You cannot purchase this listing");
        }

        Chat chat = chatService.getOrCreate(buyer, seller);

        Wallet buyerWallet = walletService.getByUsername(authentication.getName());

        BigDecimal totalPrice = listing.getPrice().multiply(new BigDecimal(request.quantity()));

        listingService.decreaseQuantity(listing, request.quantity());

        walletService.debit(buyerWallet.getId(), totalPrice);

        BigDecimal commissionAmount = totalPrice
                .multiply(commissionRate)
                .movePointLeft(2)
                .setScale(2, RoundingMode.HALF_UP);

        Order order = Order.builder()

                .buyer(buyer)
                .seller(seller)
                .listing(listing)
                .quantity(request.quantity())
                .commissionAmount(commissionAmount)
                .commissionRate(commissionRate)
                .title(listing.getTitle())
                .description(listing.getDescription())
                .unitPrice(listing.getPrice())
                .totalPrice(totalPrice)
                .build();

        orderRepository.save(order);

        frozenMoneyService.freeze(order);


        return toResponse(order, chat.getId().toString());
    }

    public Page<OrderResponse> getMine(String side, Pageable pageable, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse getById(Long id, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse deliver(Long id, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse confirm(Long id, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse dispute(Long id, DisputeRequest request, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public Page<OrderResponse> getByStatus(String status, Pageable pageable) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public OrderResponse resolve(Long id, ResolveDisputeRequest request, Authentication authentication) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    private CreateOrderResponse toResponse(Order order, String chatId) {
        OrderResponse response = new OrderResponse(
                order.getId(),
                order.getListing().getId(),
                order.getBuyer().getId(),
                order.getSeller().getId(),
                order.getTitle(),
                order.getDescription(),
                order.getUnitPrice(),
                order.getQuantity(),
                order.getTotalPrice(),
                order.getStatus(),
                null,
                null,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
        return new CreateOrderResponse(response, chatId);
    }
}
