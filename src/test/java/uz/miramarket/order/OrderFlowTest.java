package uz.miramarket.order;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.common.exception.ListingConflictException;
import uz.miramarket.common.exception.OrderForbiddenException;
import uz.miramarket.listing.domain.Listing;
import uz.miramarket.listing.domain.ListingStatus;
import uz.miramarket.order.api.CreateOrderRequest;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.order.repository.FrozenMoneyRepository;
import uz.miramarket.order.service.OrderService;
import uz.miramarket.user.domain.User;
import uz.miramarket.wallet.domain.Wallet;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class OrderFlowTest {
    @Autowired EntityManager em;
    @Autowired OrderService orders;
    @Autowired FrozenMoneyRepository funds;

    private User user() {
        String name = UUID.randomUUID().toString();
        var user = User.builder().username(name).email(name + "@example.org").build();
        em.persist(user);
        return user;
    }

    @Test
    void purchaseDeliveryAndConfirmationAreScopedToParticipants() {
        var buyer = user();
        var seller = user();
        var buyerAuth = new TestingAuthenticationToken(buyer.getUsername(), null);
        var sellerAuth = new TestingAuthenticationToken(seller.getUsername(), null);
        var other = new TestingAuthenticationToken(user().getUsername(), null);
        var wallet = Wallet.builder().owner(buyer).balance(new BigDecimal("20000.00")).build();
        em.persist(wallet);
        var listing = Listing.builder().seller(seller).quantity(2).title("Item").description("Test item")
                .commissionRate(BigDecimal.TEN).price(new BigDecimal("5000.00")).status(ListingStatus.ACTIVE).build();
        em.persist(listing);
        em.flush();
        em.clear();

        var order = orders.create(new CreateOrderRequest(listing.getId(), 2, new BigDecimal("5000")), buyerAuth).order();
        em.flush();
        em.clear();
        assertEquals(ListingStatus.OUT_OF_STOCK, em.find(Listing.class, listing.getId()).getStatus());
        assertEquals(new BigDecimal("10000.00"), em.find(Wallet.class, wallet.getId()).getBalance());
        assertEquals(new BigDecimal("10000.00"), orders.getSalesSummary(sellerAuth).held());
        assertEquals(0, orders.getSalesSummary(other).held().signum());

        var page = PageRequest.of(0, 10);
        assertEquals(order.id(), orders.getMine("buyer", page, buyerAuth).getContent().getFirst().id());
        assertEquals(buyer.getUsername(), orders.getMine("seller", page, sellerAuth).getContent().getFirst().buyerUsername());
        assertTrue(orders.getMine("buyer", page, sellerAuth).isEmpty());
        assertTrue(orders.getMine("seller", page, other).isEmpty());
        assertTrue(orders.getMine("buyer", page, other).isEmpty());
        assertEquals(OrderStatus.DELIVERED, orders.deliver(order.id(), sellerAuth).status());
        assertEquals(OrderStatus.COMPLETED, orders.confirm(order.id(), buyerAuth).status());
        em.flush();
        em.clear();
        assertNotNull(funds.findByOrder_Id(order.id()).orElseThrow().getReleaseAt());
        assertThrows(OrderForbiddenException.class, () -> orders.confirm(order.id(), other));
        assertThrows(OrderForbiddenException.class, () -> orders.deliver(order.id(), other));
    }

    @Test
    void changedPriceRejectsPurchaseBeforeDebit() {
        var buyer = user();
        var wallet = Wallet.builder().owner(buyer).balance(new BigDecimal("20000.00")).build();
        em.persist(wallet);
        var listing = Listing.builder().seller(user()).quantity(2).title("Item").description("Test item")
                .commissionRate(BigDecimal.TEN).price(new BigDecimal("6000.00")).status(ListingStatus.ACTIVE).build();
        em.persist(listing);
        em.flush();
        em.clear();

        var request = new CreateOrderRequest(listing.getId(), 1, new BigDecimal("5000.00"));
        var auth = new TestingAuthenticationToken(buyer.getUsername(), null);
        assertThrows(ListingConflictException.class, () -> orders.create(request, auth));
        assertEquals(new BigDecimal("20000.00"), em.find(Wallet.class, wallet.getId()).getBalance());
        assertEquals(2, em.find(Listing.class, listing.getId()).getQuantity());
    }

    @Test
    void invalidSideDoesNotReturnOrders() {
        var auth = new TestingAuthenticationToken("user", null);
        var error = assertThrows(ResponseStatusException.class,
                () -> orders.getMine("all", PageRequest.of(0, 10), auth));
        assertEquals(400, error.getStatusCode().value());
    }
}
