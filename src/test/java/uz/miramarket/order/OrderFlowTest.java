package uz.miramarket.order;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import uz.miramarket.catalog.category.domain.Category;
import uz.miramarket.catalog.game.domain.Game;
import uz.miramarket.chat.api.MessageResponse;
import uz.miramarket.chat.api.SendMessageRequest;
import uz.miramarket.chat.domain.Chat;
import uz.miramarket.chat.domain.MessageType;
import uz.miramarket.chat.service.ChatService;
import uz.miramarket.common.exception.ListingConflictException;
import uz.miramarket.common.exception.OrderForbiddenException;
import uz.miramarket.listing.domain.Listing;
import uz.miramarket.listing.domain.ListingStatus;
import uz.miramarket.order.api.CreateOrderRequest;
import uz.miramarket.order.api.DisputeRequest;
import uz.miramarket.order.api.ResolveDisputeRequest;
import uz.miramarket.order.service.FrozenMoneyService;
import uz.miramarket.common.exception.FrozenMoneyConflictException;
import uz.miramarket.order.domain.DisputeDecision;
import uz.miramarket.order.domain.FrozenMoneyStatus;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.order.repository.FrozenMoneyRepository;
import uz.miramarket.order.service.OrderService;
import uz.miramarket.security.jwt.JwtService;
import uz.miramarket.user.domain.Role;
import uz.miramarket.user.domain.User;
import uz.miramarket.wallet.domain.Wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class OrderFlowTest {
    @Autowired EntityManager em;
    @Autowired OrderService orders;
    @Autowired ChatService chats;
    @Autowired FrozenMoneyRepository funds;
    @Autowired FrozenMoneyService money;

    private User user() {
        String name = UUID.randomUUID().toString();
        var user = User.builder().username(name).email(name + "@example.org").build();
        em.persist(user);
        return user;
    }

    @Test
    void buyerReviewAppearsOnCompletedPurchaseAndSellerPage(
            @Autowired WebApplicationContext context, @Autowired JwtService jwt
    ) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var buyer = user();
        var seller = user();
        var token = "Bearer " + jwt.generateAccessToken(buyer);
        var sellerUrl = "/api/users/" + seller.getId();
        var price = new BigDecimal("5000.00");
        em.persist(Wallet.builder().owner(buyer).balance(price).build());
        var listing = Listing.builder().seller(seller).quantity(1).title("Item").description("Test")
                .commissionRate(BigDecimal.TEN).price(price).status(ListingStatus.ACTIVE).build();
        em.persist(listing);
        var auth = new TestingAuthenticationToken(buyer.getUsername(), null);
        var id = orders.create(new CreateOrderRequest(listing.getId(), 1, price), auth, UUID.randomUUID()).order().id();
        orders.deliver(id, new TestingAuthenticationToken(seller.getUsername(), null));
        orders.confirm(id, auth);
        em.flush();
        em.clear();

        mvc.perform(get(sellerUrl + "/rating").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reviewCount").value(0));
        var url = "/api/orders/" + id + "/review";
        mvc.perform(post(url).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":6}")).andExpect(status().isBadRequest());
        mvc.perform(post(url).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4,\"text\":\"Спасибо\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.rating").value(4));
        em.flush();
        em.clear();
        mvc.perform(get("/api/orders/mine?side=buyer").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].reviewRating").value(4));
        mvc.perform(get("/api/orders/{id}", id).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reviewRating").value(4));
        mvc.perform(get(sellerUrl + "/rating").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reviewCount").value(1))
                .andExpect(jsonPath("$.averageRating").value(4.0));
        mvc.perform(get(sellerUrl + "/reviews").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].authorUsername").value(buyer.getUsername()))
                .andExpect(jsonPath("$.items[0].text").value("Спасибо"))
                .andExpect(jsonPath("$.items[0].product").doesNotExist());
        mvc.perform(get(sellerUrl + "/reviews?rating=5").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        var game = Game.builder().name("Game").slug(UUID.randomUUID().toString()).build();
        em.persist(game);
        var category = Category.builder().game(game).name("Category").slug("test").build();
        em.persist(category);
        var active = em.find(Listing.class, listing.getId());
        active.setCategory(category);
        active.setQuantity(1);
        active.setStatus(ListingStatus.ACTIVE);
        em.flush();
        em.clear();
        mvc.perform(get(sellerUrl + "/reviews?rating=4&withText=true&oldestFirst=true").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].product.id").value(listing.getId()))
                .andExpect(jsonPath("$.items[0].product.title").value("Item"));
        mvc.perform(post(url).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"text\":\"\"}")).andExpect(status().isConflict());
    }

    @Test
    void purchaseDeliveryAndConfirmationAreScopedToParticipants(
            @Autowired WebApplicationContext context, @Autowired JwtService jwt
    ) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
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

        var key = UUID.randomUUID();
        var purchase = orders.create(new CreateOrderRequest(listing.getId(), 2, new BigDecimal("5000")), buyerAuth, key);
        var order = purchase.order();
        em.flush();
        em.clear();
        mvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + jwt.generateAccessToken(buyer))
                        .header("Idempotency-Key", key.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"listingId":%d,"quantity":2,"expectedUnitPrice":5000}
                                """.formatted(listing.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.id").value(order.id()))
                .andExpect(jsonPath("$.chatId").value(purchase.chatId()));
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
        var messagesUrl = "/api/orders/" + order.id() + "/messages";
        var buyerToken = "Bearer " + jwt.generateAccessToken(buyer);
        var sellerToken = "Bearer " + jwt.generateAccessToken(seller);
        mvc.perform(get(messagesUrl).header("Authorization", sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].type").value("ORDER_CREATED"))
                .andExpect(jsonPath("$.items[0].orderId").value(order.id()))
                .andExpect(jsonPath("$.items[0].senderId").value(buyer.getId()))
                .andExpect(jsonPath("$.items[0].text").value(buyer.getUsername() + " купил у вас «Item» × 2 · Заказ №" + order.id()));
        var created = chats.getMessages(order.id(), 0L, page, buyerAuth).getContent().getFirst();
        assertEquals("Вы купили «Item» × 2 у " + seller.getUsername() + " · Заказ №" + order.id(), created.text());

        mvc.perform(post("/api/orders/{id}/deliver", order.id())
                        .header("Authorization", sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order.id").value(order.id()))
                .andExpect(jsonPath("$.order.status").value(OrderStatus.DELIVERED.name()))
                .andExpect(jsonPath("$.order.autoConfirmAt").isNotEmpty())
                .andExpect(jsonPath("$.chatId").value(purchase.chatId()));
        var delivery = chats.getMessages(order.id(), created.id(), page, buyerAuth).getContent().getFirst();
        assertEquals(MessageType.ORDER_DELIVERED, delivery.type());
        assertEquals(seller.getId(), delivery.senderId());
        assertEquals("Продавец передал товар по заказу №" + order.id(), delivery.text());

        mvc.perform(post("/api/orders/{id}/confirm", order.id())
                        .header("Authorization", buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order.id").value(order.id()))
                .andExpect(jsonPath("$.order.status").value(OrderStatus.COMPLETED.name()))
                .andExpect(jsonPath("$.order.autoConfirmAt").doesNotExist())
                .andExpect(jsonPath("$.chatId").value(purchase.chatId()));
        em.flush();
        em.clear();
        assertNotNull(funds.findByOrder_Id(order.id()).orElseThrow().getReleaseAt());
        mvc.perform(get(messagesUrl).header("Authorization", sellerToken).param("afterId", delivery.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].type").value("ORDER_COMPLETED"))
                .andExpect(jsonPath("$.items[0].senderId").value(buyer.getId()))
                .andExpect(jsonPath("$.items[0].orderId").value(order.id()))
                .andExpect(jsonPath("$.items[0].text").value("Покупатель подтвердил получение товара по заказу №" + order.id()));
        mvc.perform(get(messagesUrl).header("Authorization", buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[0].type").value("ORDER_COMPLETED"))
                .andExpect(jsonPath("$.items[1].type").value("ORDER_DELIVERED"))
                .andExpect(jsonPath("$.items[2].type").value("ORDER_CREATED"));
        assertThrows(OrderForbiddenException.class, () -> orders.confirm(order.id(), other));
        assertThrows(OrderForbiddenException.class, () -> orders.deliver(order.id(), other));
    }

    @Test
    void autoConfirmationUpdatesOrderAndChatOnce() {
        var buyer = user();
        var seller = user();
        var buyerAuth = new TestingAuthenticationToken(buyer.getUsername(), null);
        var sellerAuth = new TestingAuthenticationToken(seller.getUsername(), null);
        var price = new BigDecimal("5000.00");
        em.persist(Wallet.builder().owner(buyer).balance(price).build());
        var listing = Listing.builder().seller(seller).quantity(1).title("Item").description("Test")
                .commissionRate(BigDecimal.TEN).price(price).status(ListingStatus.ACTIVE).build();
        em.persist(listing);
        var id = orders.create(new CreateOrderRequest(listing.getId(), 1, price), buyerAuth, UUID.randomUUID()).order().id();
        orders.deliver(id, sellerAuth);
        em.flush();
        em.clear();

        var page = PageRequest.of(0, 10);
        var deadline = orders.getById(id, buyerAuth).autoConfirmAt();
        assertNotNull(deadline);
        assertEquals(deadline, orders.getMine("seller", page, sellerAuth).getContent().getFirst().autoConfirmAt());
        assertEquals(deadline, orders.getChatOrders(id, buyerAuth).getFirst().autoConfirmAt());

        orders.getById(id).setAutoConfirmAt(Instant.now().minusSeconds(1));
        orders.autoConfirm(id);
        orders.autoConfirm(id);
        em.flush();
        em.clear();

        assertEquals(OrderStatus.COMPLETED, orders.getById(id, buyerAuth).status());
        assertNull(orders.getChatOrders(id, sellerAuth).getFirst().autoConfirmAt());
        assertEquals(1, chats.getMessages(id, 0L, page, buyerAuth).stream()
                .filter(message -> message.type() == MessageType.ORDER_AUTO_CONFIRMED).count());
    }

    @Test
    void purchaseChatReturnsHistoryAndOnlyNewMessagesToParticipants(
            @Autowired WebApplicationContext context, @Autowired JwtService jwt, @Autowired ObjectMapper json
    ) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var buyer = user();
        var seller = user();
        var buyerAuth = new TestingAuthenticationToken(buyer.getUsername(), null);
        var buyerToken = "Bearer " + jwt.generateAccessToken(buyer);
        var sellerToken = "Bearer " + jwt.generateAccessToken(seller);
        var outsiderToken = "Bearer " + jwt.generateAccessToken(user());
        var price = new BigDecimal("5000.00");
        em.persist(Wallet.builder().owner(buyer).balance(price).build());
        var listing = Listing.builder().seller(seller).quantity(2).title("Item").description("Test item")
                .commissionRate(BigDecimal.TEN).price(price).status(ListingStatus.ACTIVE).build();
        em.persist(listing);
        em.flush();

        var purchase = orders.create(new CreateOrderRequest(listing.getId(), 1, price), buyerAuth, UUID.randomUUID());
        var orderId = purchase.order().id();
        var chat = em.find(Chat.class, UUID.fromString(purchase.chatId()));
        assertEquals(chat.getId(), chats.getOrCreate(seller, buyer).getId());
        em.flush();
        em.clear();

        String url = "/api/orders/" + orderId + "/messages";
        String text = "я".repeat(4000);
        var sent = mvc.perform(post(url).header("Authorization", buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(new SendMessageRequest(text))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderId").value(buyer.getId()))
                .andExpect(jsonPath("$.type").value("TEXT"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn().getResponse();
        var first = json.readValue(sent.getContentAsByteArray(), MessageResponse.class);
        var answer = mvc.perform(post(url).header("Authorization", sellerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Hello\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderId").value(seller.getId()))
                .andReturn().getResponse();
        var reply = json.readValue(answer.getContentAsByteArray(), MessageResponse.class);
        em.flush();
        em.clear();

        mvc.perform(get(url).header("Authorization", buyerToken).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxPage").value(3))
                .andExpect(jsonPath("$.items[0].id").value(reply.id()))
                .andExpect(jsonPath("$.items[0].orderId").value(orderId))
                .andExpect(jsonPath("$.items[0].senderUsername").value(seller.getUsername()));
        mvc.perform(get(url).header("Authorization", sellerToken).param("size", "1").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].text").value(text));
        mvc.perform(get(url).header("Authorization", sellerToken).param("size", "1").param("page", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].text").value(buyer.getUsername() + " купил у вас «Item» · Заказ №" + orderId));
        mvc.perform(get(url).header("Authorization", buyerToken).param("afterId", first.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].text").value("Hello"));
        mvc.perform(get(url).header("Authorization", sellerToken).param("afterId", reply.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(get(url).header("Authorization", outsiderToken)).andExpect(status().isForbidden());
        mvc.perform(post(url).header("Authorization", outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"No\"}"))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @EnumSource(DisputeDecision.class)
    void disputeRestrictsChatAndSettlesOnce(DisputeDecision decision,
            @Autowired WebApplicationContext context, @Autowired JwtService jwt) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var buyer = user();
        var seller = user();
        var admin = user();
        admin.setRole(Role.ROLE_ADMIN);
        var buyerAuth = new TestingAuthenticationToken(buyer.getUsername(), null);
        var sellerAuth = new TestingAuthenticationToken(seller.getUsername(), null);
        var buyerToken = "Bearer " + jwt.generateAccessToken(buyer);
        var sellerToken = "Bearer " + jwt.generateAccessToken(seller);
        var adminToken = "Bearer " + jwt.generateAccessToken(admin);
        var outsiderToken = "Bearer " + jwt.generateAccessToken(user());
        var price = new BigDecimal("5000.00");
        var wallet = Wallet.builder().owner(buyer).balance(new BigDecimal("10000.00")).build();
        em.persist(wallet);
        var listing = Listing.builder().seller(seller).quantity(2).title("Game").description("Test")
                .commissionRate(BigDecimal.TEN).price(price).status(ListingStatus.ACTIVE).build();
        em.persist(listing);
        em.flush();
        var request = new CreateOrderRequest(listing.getId(), 1, price);
        Long id = orders.create(request, buyerAuth, UUID.randomUUID()).order().id();
        em.flush();
        em.clear();
        Long otherId = orders.create(request, buyerAuth, UUID.randomUUID()).order().id();
        String path = "/api/orders/" + id;
        String queue = "/api/admin/orders?status=DISPUTED";
        String resolve = "/api/admin/orders/" + id + "/resolve";
        String report = "{\"reason\":\"Не получил товар\"}";
        String result = "{\"decision\":\"" + decision + "\",\"resolution\":\"Проверено\"}";
        mvc.perform(post(path + "/dispute").header("Authorization", outsiderToken)
                .contentType(MediaType.APPLICATION_JSON).content(report)).andExpect(status().isForbidden());
        orders.deliver(id, sellerAuth);
        for (String token : new String[]{buyerToken, sellerToken}) {
            mvc.perform(get(path + "/chat-orders").header("Authorization", token))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(otherId))
                    .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"))
                    .andExpect(jsonPath("$[1].id").value(id))
                    .andExpect(jsonPath("$[1].buyerId").value(buyer.getId()))
                    .andExpect(jsonPath("$[1].sellerId").value(seller.getId()))
                    .andExpect(jsonPath("$[1].status").value("DELIVERED"));
        }
        mvc.perform(get(path + "/messages").header("Authorization", adminToken)).andExpect(status().isForbidden());
        mvc.perform(post(path + "/dispute").header("Authorization", buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(report))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DISPUTED"));
        em.flush();
        em.clear();
        assertNull(funds.findByOrder_Id(id).orElseThrow().getReleaseAt());
        mvc.perform(post(path + "/dispute").header("Authorization", sellerToken)
                .contentType(MediaType.APPLICATION_JSON).content(report)).andExpect(status().isConflict());
        mvc.perform(post(path + "/confirm").header("Authorization", buyerToken)).andExpect(status().isConflict());
        mvc.perform(get(queue).header("Authorization", buyerToken)).andExpect(status().isForbidden());
        mvc.perform(get(queue).header("Authorization", adminToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].fundsStatus").value("HELD"))
                .andExpect(jsonPath("$.items[0].disputeReason").value("Не получил товар"));
        mvc.perform(get(path + "/messages").header("Authorization", outsiderToken)).andExpect(status().isForbidden());
        mvc.perform(get(path + "/messages").header("Authorization", adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[0].type").value("ORDER_DISPUTED"));
        mvc.perform(post(path + "/messages").header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Что произошло?\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("ADMIN_REPLY"))
                .andExpect(jsonPath("$.senderId").value(admin.getId()));
        mvc.perform(get(path + "/messages").header("Authorization", sellerToken))
                .andExpect(jsonPath("$.items[0].type").value("ADMIN_REPLY"));
        mvc.perform(post(resolve).header("Authorization", buyerToken)
                .contentType(MediaType.APPLICATION_JSON).content(result)).andExpect(status().isForbidden());
        boolean refund = decision == DisputeDecision.CANCEL;
        mvc.perform(post(resolve).header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(result))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(refund ? "CANCELLED" : "COMPLETED"))
                .andExpect(jsonPath("$.resolution").value("Проверено"));
        mvc.perform(post(resolve).header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON).content(result)).andExpect(status().isConflict());
        em.flush();
        em.clear();
        var held = funds.findByOrder_Id(id).orElseThrow();
        assertEquals(refund ? FrozenMoneyStatus.REFUNDED : FrozenMoneyStatus.HELD, held.getStatus());
        assertEquals(refund, held.getReleaseAt() == null);
        assertEquals(refund ? price : new BigDecimal("0.00"), em.find(Wallet.class, wallet.getId()).getBalance());
        mvc.perform(get(path + "/messages").header("Authorization", adminToken)).andExpect(status().isForbidden());
        mvc.perform(get(path + "/messages").header("Authorization", buyerToken))
                .andExpect(jsonPath("$.items[0].type").value("DISPUTE_RESOLVED"));
        mvc.perform(get(path + "/chat-orders").header("Authorization", buyerToken))
                .andExpect(jsonPath("$[1].status").value(refund ? "CANCELLED" : "COMPLETED"));
    }

    @ParameterizedTest
    @CsvSource({"IN_PROGRESS,true", "IN_PROGRESS,false", "DELIVERED,true", "DELIVERED,false",
            "COMPLETED,true", "COMPLETED,false", "CANCELLED,true", "CANCELLED,false"})
    void eitherParticipantCanDisputeAndReopen(OrderStatus initial, boolean sellerOpens) {
        var buyer = user();
        var seller = user();
        var admin = user();
        admin.setRole(Role.ROLE_ADMIN);
        var buyerAuth = new TestingAuthenticationToken(buyer.getUsername(), null);
        var sellerAuth = new TestingAuthenticationToken(seller.getUsername(), null);
        var adminAuth = new TestingAuthenticationToken(admin.getUsername(), null, "ROLE_ADMIN");
        var price = new BigDecimal("5000.00");
        var wallet = Wallet.builder().owner(buyer).balance(price).build();
        em.persist(wallet);
        var listing = Listing.builder().seller(seller).quantity(1).title("Game").description("Test")
                .commissionRate(BigDecimal.TEN).price(price).status(ListingStatus.ACTIVE).build();
        em.persist(listing);
        var id = orders.create(new CreateOrderRequest(listing.getId(), 1, price), buyerAuth, UUID.randomUUID()).order().id();
        var cancel = new ResolveDisputeRequest(DisputeDecision.CANCEL, "Refund");
        var complete = new ResolveDisputeRequest(DisputeDecision.COMPLETE, "Complete");
        if (initial != OrderStatus.IN_PROGRESS) orders.deliver(id, sellerAuth);
        if (initial == OrderStatus.COMPLETED) orders.confirm(id, buyerAuth);
        if (initial == OrderStatus.CANCELLED) {
            orders.dispute(id, new DisputeRequest("Previous dispute"), buyerAuth);
            orders.resolve(id, cancel, adminAuth);
        }
        em.flush();
        em.clear();
        var scheduled = funds.findByOrder_Id(id).orElseThrow().getReleaseAt();
        var opened = orders.dispute(id, new DisputeRequest("  Test reason  "), sellerOpens ? sellerAuth : buyerAuth);
        assertEquals(OrderStatus.DISPUTED, opened.status());
        assertNull(opened.autoConfirmAt());
        assertNull(opened.resolution());
        assertEquals("Test reason", opened.disputeReason());
        var event = chats.getMessages(id, null, PageRequest.of(0, 1, org.springframework.data.domain.Sort.by("id").descending()),
                buyerAuth).getContent().getFirst();
        assertEquals(MessageType.ORDER_DISPUTED, event.type());
        assertEquals(sellerOpens ? seller.getId() : buyer.getId(), event.senderId());
        assertTrue(event.text().contains(sellerOpens ? "Продавец" : "Покупатель"));
        if (initial == OrderStatus.CANCELLED) {
            assertThrows(FrozenMoneyConflictException.class, () -> orders.resolve(id, complete, adminAuth));
            orders.resolve(id, cancel, adminAuth);
            em.flush();
            em.clear();
            assertEquals(price, em.find(Wallet.class, wallet.getId()).getBalance());
            return;
        }
        orders.resolve(id, complete, adminAuth);
        var held = funds.findByOrder_Id(id).orElseThrow();
        assertNotNull(held.getReleaseAt());
        if (scheduled != null) assertEquals(scheduled, held.getReleaseAt());
        var sellerWallet = Wallet.builder().owner(seller).balance(BigDecimal.ZERO).build();
        em.persist(sellerWallet);
        held.setReleaseAt(java.time.Instant.now().minusSeconds(60));
        em.flush();
        em.clear();
        money.release(held.getId());
        orders.dispute(id, new DisputeRequest("After payout"), sellerOpens ? sellerAuth : buyerAuth);
        assertThrows(FrozenMoneyConflictException.class, () -> orders.resolve(id, cancel, adminAuth));
        orders.resolve(id, complete, adminAuth);
        em.flush();
        em.clear();
        assertEquals(new BigDecimal("4500.00"), em.find(Wallet.class, sellerWallet.getId()).getBalance());
        assertEquals(0, em.find(Wallet.class, wallet.getId()).getBalance().signum());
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
        assertThrows(ListingConflictException.class, () -> orders.create(request, auth, UUID.randomUUID()));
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
