package uz.miramarket.auth;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.WebApplicationContext;
import uz.miramarket.auth.service.AuthService;
import uz.miramarket.common.exception.ErrorResponseDTO;
import uz.miramarket.security.oauth2.api.OAuth2CompleteRequest;
import uz.miramarket.security.oauth2.api.OAuth2RegistrationData;
import uz.miramarket.security.oauth2.service.OAuth2CodeService;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.repository.UserRepository;
import uz.miramarket.wallet.service.WalletService;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.oauth2.registration-ttl=120s", "server.address=127.0.0.1"})
class RegistrationTransactionTest {
    @Value("${local.server.port}") int port;
    @Autowired WebApplicationContext context;
    @Autowired OAuth2CodeService codes;
    @Autowired AuthService auth;
    @Autowired UserRepository users;
    @Autowired StringRedisTemplate redis;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean WalletService wallets;

    private final String subject = UUID.randomUUID().toString();
    private final String username = "test" + subject;
    private final String email = username + "@example.org";
    private String code;
    private String key;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        code = codes.generateCode(new OAuth2RegistrationData(subject, email, null, null));
        key = "oauth2:registration:" + code;
    }

    @AfterEach
    void cleanup() {
        redis.delete(key);
        users.findByEmailIgnoreCase(email).ifPresent(user -> {
            jdbc.update("delete from refresh_tokens where username = ?", user.getUsername());
            jdbc.update("delete from wallets where owner_id = ?", user.getId());
            users.delete(user);
        });
    }

    private MockMultipartHttpServletRequestBuilder registration(String name) {
        var request = multipart("/api/auth/oauth2/complete-registration")
                .file(new MockMultipartFile("user", "blob", "application/json",
                        ("{\"username\":\"" + name + "\"}").getBytes(StandardCharsets.UTF_8)));
        request.cookie(new Cookie("oauth2_registration", code)).header("X-OAuth-Request", "true");
        return request;
    }

    @Test
    void emailRegistrationAllowsAnotherAccountWithoutGoogleId() throws Exception {
        User existing = users.save(User.builder().username("other" + username).email("other" + email).build());
        try {
            redis.delete(key);
            code = codes.generateCode(new OAuth2RegistrationData(null, email, null, null));
            key = "oauth2:registration:" + code;
            mvc.perform(registration(username)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.refreshToken").isNotEmpty());
            User created = users.findByEmailIgnoreCase(email).orElseThrow();
            assertNotEquals(existing.getId(), created.getId());
            assertNull(created.getGoogleId());
            assertNotNull(wallets.getByUsername(username));
            mvc.perform(registration(username)).andExpect(status().isUnauthorized());
        } finally {
            users.delete(existing);
        }
    }

    @Test
    void multipartLimitReturns413WithoutSpendingCode() {
        var parts = new LinkedMultiValueMap<String, Object>();
        parts.add("avatar", new ByteArrayResource(new byte[5 * 1024 * 1024 + 1]) {
            @Override
            public String getFilename() {
                return "large.png";
            }
        });
        var client = RestClient.create("http://127.0.0.1:" + port);
        var error = assertThrows(HttpClientErrorException.class, () -> client.post()
                .uri("/api/auth/oauth2/complete-registration")
                .header("X-OAuth-Request", "true")
                .cookie("oauth2_registration", code)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parts).retrieve().toBodilessEntity());
        assertEquals(413, error.getStatusCode().value());
        assertEquals(413, error.getResponseBodyAs(ErrorResponseDTO.class).code());
        assertTrue(redis.hasKey(key));
    }

    @Test
    void committedIdentityRejectsStaleRedisEntry() throws Exception {
        String stale = redis.opsForValue().get(key);
        mvc.perform(registration(username)).andExpect(status().isOk());
        redis.opsForValue().set(key, stale, Duration.ofSeconds(10));
        mvc.perform(registration("new" + username)).andExpect(status().isUnauthorized());
        verify(wallets, times(1)).createWallet(any());
    }

    @Test
    void expiredCodeIsUnauthorized() throws Exception {
        redis.expire(key, Duration.ZERO);
        mvc.perform(registration(username)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void retryWithDifferentUsernameKeepsOriginalExpiry() throws Exception {
        User taken = users.save(User.builder().username(username).email("other" + email).build());
        try {
            assertTrue(redis.getExpire(key) <= 120);
            redis.expire(key, Duration.ofSeconds(45));
            mvc.perform(registration(username)).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value(409));
            assertTrue(redis.getExpire(key) <= 45);
            mvc.perform(registration("new" + username)).andExpect(status().isOk());
            assertFalse(redis.hasKey(key));
        } finally {
            users.delete(taken);
        }
    }

    @Test
    void invalidAvatarAllowsRetry() throws Exception {
        mvc.perform(registration(username).file("avatar", new byte[]{1, 2, 3}))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(registration(username)).andExpect(status().isOk());
        mvc.perform(registration(username)).andExpect(status().isUnauthorized());
    }

    @Test
    void walletFailureRollsBackUserAndAllowsRetry() throws Exception {
        doThrow(new IllegalStateException("Wallet failure")).doCallRealMethod().when(wallets).createWallet(any());
        assertThrows(IllegalStateException.class, () ->
                auth.completeRegistration(code, new OAuth2CompleteRequest(username), null));
        assertTrue(users.findByGoogleId(subject).isEmpty());
        assertTrue(redis.hasKey(key));
        mvc.perform(registration(username)).andExpect(status().isOk());
        assertNotNull(wallets.getByUsername(username));
    }

    @Test
    void concurrentRegistrationsIssueOneTokenPair() throws Exception {
        var start = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Integer> attempt = () -> {
                start.await(5, TimeUnit.SECONDS);
                var result = mvc.perform(registration(username)).andReturn();
                return result.getResponse().getStatus();
            };
            var first = executor.submit(attempt);
            var second = executor.submit(attempt);
            var statuses = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(List.of(200, 401), statuses.stream().sorted().toList());
        }
        assertEquals(1, jdbc.queryForObject("select count(*) from refresh_tokens where username = ?",
                Integer.class, username));
        verify(wallets, times(1)).createWallet(any());
        assertFalse(redis.hasKey(key));
    }
}
