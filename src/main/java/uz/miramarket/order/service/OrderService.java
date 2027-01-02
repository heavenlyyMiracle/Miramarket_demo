package uz.miramarket.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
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
import uz.miramarket.common.exception.*;
import uz.miramarket.listing.domain.Listing;
import uz.miramarket.listing.domain.ListingStatus;
import uz.miramarket.listing.exception.ListingForbiddenException;
import uz.miramarket.listing.exception.ListingNotFoundException;
import uz.miramarket.listing.repository.ListingRepository;
import uz.miramarket.listing.service.ListingService;
import uz.miramarket.order.api.*;
import uz.miramarket.order.domain.DisputeDecision;
import uz.miramarket.order.domain.Order;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.order.repository.OrderRepository;
import uz.miramarket.payment.exception.IdempotencyConflictException;
import uz.miramarket.review.domain.Review;
import uz.miramarket.review.repository.ReviewRepository;
import uz.miramarket.user.domain.Role;
import uz.miramarket.user.domain.Status;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.service.UserService;
import uz.miramarket.wallet.domain.Wallet;
import uz.miramarket.wallet.service.WalletService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hibernate.exception.ConstraintViolationException;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final ChatService chatService;
    private final ListingService listingService;
    private final ListingRepository listingRepository;
    private final UserService userService;
    private final WalletService walletService;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final FrozenMoneyService frozenMoneyService;

    @Value("${marketplace.auto-confirm-delay}")
    private Duration autoConfirmDuration;

    @Retryable(
            includes = {ChatCreationConflictException.class, OrderCreationConflictException.class},
            maxRetries = 1,
            delay = 0
    )
    @Transactional
    public CreateOrderResponse create(CreateOrderRequest request, Authentication authentication, UUID idempotencyKey) {



        User buyer = userService.getByUsername(authentication.getName());

        Optional<Order> optionalOrder = orderRepository.findByBuyerIdAndIdempotencyKey(buyer.getId(), idempotencyKey);

        if (optionalOrder.isPresent()) {
            return handleExistingOrder(optionalOrder.get(), request);
        }

        Listing listing = listingRepository.findById(request.listingId()).orElseThrow(() -> new ListingNotFoundException("listing not found"));
        User seller = listing.getSeller();

        if (seller.getStatus() != Status.ACTIVE) throw new ListingForbiddenException("Seller is unavailable");

        if (buyer.getId().equals(seller.getId())) {
            throw new SelfPurchaseException("You cannot purchase your own listing");
        }

        if (!listing.getStatus().equals(ListingStatus.ACTIVE)) {

            Optional<Order> optional = orderRepository.findByBuyerIdAndIdempotencyKey(buyer.getId(), idempotencyKey);

            if (optional.isPresent()) {
                return handleExistingOrder(optional.get(), request);
            }
            throw new ListingForbiddenException("You cannot purchase this listing");
        }

        if (request.expectedUnitPrice() != null && listing.getPrice().compareTo(request.expectedUnitPrice()) != 0) {
            throw new ListingConflictException("Listing price changed");
        }

        Wallet buyerWallet = walletService.getByUsername(authentication.getName());

        BigDecimal totalPrice = listing.getPrice().multiply(new BigDecimal(request.quantity()));



        BigDecimal commissionAmount = totalPrice
                .multiply(listing.getCommissionRate())
                .movePointLeft(2)
                .setScale(2, RoundingMode.HALF_UP);

        Order order = Order.builder()

                .buyer(buyer)
                .seller(seller)
                .listing(listing)
                .quantity(request.quantity())
                .commissionAmount(commissionAmount)
                .commissionRate(listing.getCommissionRate())
                .title(listing.getTitle())
                .description(listing.getDescription())
                .unitPrice(listing.getPrice())
                .totalPrice(totalPrice)
                .idempotencyKey(idempotencyKey)
                .build();

        try {
            orderRepository.saveAndFlush(order);
        } catch (DataIntegrityViolationException e) {
            if (isIdempotencyConflict(e)) {
                throw new OrderCreationConflictException("Idempotency conflict");
            }
            throw e;
        }


        listingService.decreaseQuantity(listing, request.quantity());

        walletService.debit(buyerWallet.getId(), totalPrice);

        frozenMoneyService.freeze(order);

        Chat chat = chatService.recordPurchase(order);

        return toResponse(order, chat);
    }

    public Order getById(Long orderId) {

        return orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException("order not found"));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getMine(String side, Pageable pageable, Authentication authentication) {
        String username = authentication.getName();
        Page<Order> orders = switch (side) {
            case "buyer" -> orderRepository.findByBuyer_UsernameOrderByIdDesc(username, pageable);
            case "seller" -> orderRepository.findBySeller_UsernameOrderByIdDesc(username, pageable);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected buyer or seller");
        };
        var completed = orders.stream().filter(order -> order.getStatus() == OrderStatus.COMPLETED)
                .map(Order::getId).toList();
        if (completed.isEmpty()) return orders.map(this::toResponse);

        var ratings = reviewRepository.findByOrderIdIn(completed).stream()
                .collect(Collectors.toMap(review -> review.getOrder().getId(), Review::getRating));
        return orders.map(order -> toOrderResponse(order, ratings.get(order.getId())));
    }

    @Transactional(readOnly = true)
    public SalesSummary getSalesSummary(Authentication authentication) {
        String id = userService.getByUsername(authentication.getName()).getId();
        return new SalesSummary(frozenMoneyService.getFrozenMoney(id),
                frozenMoneyService.getEarnedMoney(id), frozenMoneyService.getRefusedMoney(id));
    }

    @Transactional(readOnly = true)
    public List<ChatOrder> getChatOrders(Long id, Authentication authentication) {
        Order order = getById(id);
        User buyer = order.getBuyer();
        User seller = order.getSeller();
        if (buyer.getUsername().equals(authentication.getName())) {
            return orderRepository.findChatOrders(buyer, seller);
        }
        if (seller.getUsername().equals(authentication.getName())) {
            return orderRepository.findChatOrders(seller, buyer);
        }
        throw new OrderForbiddenException("Not an order participant");
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long id, Authentication authentication) {

        Order order = orderRepository.findDetailedById(id).orElseThrow(() -> new OrderNotFoundException("order not found"));

        if (!hasAccess(authentication, order)) {
            throw new OrderForbiddenException("You are not allowed to view this order");
        }

        Integer rating = null;

        if (order.getStatus() == OrderStatus.COMPLETED) {
            rating = reviewRepository.findRatingByOrderId(order.getId()).orElse(null);
        }

        return toOrderResponse(order, rating);

    }

    @Transactional
    public CreateOrderResponse deliver(Long id, Authentication authentication) {

        Order order = getById(id);

        if (!order.getSeller().getUsername().equals(authentication.getName())) {
            throw new OrderForbiddenException("You cant deliver this order");
        }

        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new OrderAlreadyDeliveredException("This order is already delivered");
        }

        order.setStatus(OrderStatus.DELIVERED);

        order.setAutoConfirmAt(Instant.now().plus(autoConfirmDuration));

        Chat chat = chatService.recordDelivery(order);
        return toResponse(order, chat);
    }

    @Transactional
    public CreateOrderResponse confirm(Long id, Authentication authentication) {
        Order order = getById(id);

        if (!order.getBuyer().getUsername().equals(authentication.getName())) {
            throw new OrderForbiddenException("You cant confirm this order");
        }

        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new OrderStatusConflictException("Only delivered orders can be confirmed");
        }

        order.setStatus(OrderStatus.COMPLETED);
        order.setAutoConfirmAt(null);

        frozenMoneyService.scheduleRelease(order);

        Chat chat = chatService.recordConfirmation(order);
        return toResponse(order, chat);
    }

    @Transactional
    public OrderResponse dispute(Long id, DisputeRequest request, Authentication authentication) {
        Order order = getById(id);
        User opener;
        if (order.getBuyer().getUsername().equals(authentication.getName())) {
            opener = order.getBuyer();
        } else if (order.getSeller().getUsername().equals(authentication.getName())) {
            opener = order.getSeller();
        } else {
            throw new OrderForbiddenException("Not an order participant");
        }
        if (order.getStatus() == OrderStatus.DISPUTED) {
            throw new OrderStatusConflictException("Dispute already open");
        }
        frozenMoneyService.lockForDispute(order);
        order.setStatus(OrderStatus.DISPUTED);
        order.setAutoConfirmAt(null);
        order.setDisputeReason(request.reason().strip());
        order.setResolution(null);
        chatService.recordDispute(order, opener);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<AdminDisputeResponse> getByStatus(String status, Pageable pageable, Authentication authentication) {
        if (!OrderStatus.DISPUTED.name().equals(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected DISPUTED");
        }
        return frozenMoneyService.disputedOrders(authentication.getName(), pageable)
                .map(funds -> new AdminDisputeResponse(toResponse(funds.getOrder()), funds.getStatus(), funds.getReleaseAt()));
    }

    @Transactional
    public OrderResponse resolve(Long id, ResolveDisputeRequest request, Authentication authentication) {
        Order order = getById(id);
        if (order.getBuyer().getUsername().equals(authentication.getName())
                || order.getSeller().getUsername().equals(authentication.getName())) {
            throw new OrderForbiddenException("Cannot review your own order");
        }
        if (order.getStatus() != OrderStatus.DISPUTED) {
            throw new OrderStatusConflictException("No open dispute");
        }
        frozenMoneyService.settleDispute(order, request.decision());
        order.setResolution(request.resolution().strip());
        order.setStatus(request.decision() == DisputeDecision.CANCEL ? OrderStatus.CANCELLED : OrderStatus.COMPLETED);
        chatService.recordResolution(order, userService.getByUsername(authentication.getName()));
        return toResponse(order);
    }


    @Transactional
    public void autoConfirm(Long orderId) {

        Order order = getById(orderId);

        if (order.getAutoConfirmAt() == null) return;
        if (order.getStatus() != OrderStatus.DELIVERED) return;
        if (order.getAutoConfirmAt().isAfter(Instant.now())) return;

        order.setStatus(OrderStatus.COMPLETED);
        order.setAutoConfirmAt(null);

        frozenMoneyService.scheduleRelease(order);
        chatService.recordAutoConfirmation(order);

    }


    private CreateOrderResponse toResponse(Order order, Chat chat) {
        return new CreateOrderResponse(toResponse(order), chat.getId().toString());
    }

    private boolean isIdempotencyConflict(Throwable throwable) {

        while (throwable != null) {

            if (throwable instanceof ConstraintViolationException e) {
                return "uk_order_buyer_idempotency".equals(e.getConstraintName());
            }
            throwable = throwable.getCause();
        }
        return false;
    }

    private boolean hasAccess(Authentication authentication, Order order) {

        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(authority -> Objects.equals(authority.getAuthority(), Role.ROLE_ADMIN.name()));

        if (isAdmin) {
            return true;
        }
        String username = authentication.getName();

        return order.getBuyer().getUsername().equals(username) || order.getSeller().getUsername().equals(username);
    }

    private CreateOrderResponse handleExistingOrder(Order order, CreateOrderRequest request) {

        if (!order.getListing().getId().equals(request.listingId())
                || order.getQuantity() != request.quantity()
                || (request.expectedUnitPrice() != null && order.getUnitPrice().compareTo(request.expectedUnitPrice()) != 0 )
        ) {
            throw new IdempotencyConflictException("This idempotency has already used");
        }

        return toResponse(order, chatService.getOrCreate(order.getBuyer(), order.getSeller()));
    }


    private OrderResponse toResponse(Order order) {
        return toOrderResponse(order, null);
    }

    private OrderResponse toOrderResponse(Order order, Integer reviewRating) {
        return new OrderResponse(
                order.getId(),
                order.getListing().getId(),
                order.getBuyer().getId(),
                order.getSeller().getId(),
                order.getBuyer().getUsername(),
                order.getSeller().getUsername(),
                order.getTitle(),
                order.getDescription(),
                order.getUnitPrice(),
                order.getQuantity(),
                order.getTotalPrice(),
                order.getStatus(),
                order.getAutoConfirmAt(),
                order.getDisputeReason(),
                order.getResolution(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                reviewRating
        );
    }
}
