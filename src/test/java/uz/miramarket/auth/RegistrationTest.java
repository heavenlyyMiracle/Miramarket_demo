package uz.miramarket.auth;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.web.servlet.MockMvc;
import uz.miramarket.auth.repository.RefreshTokenRepository;
import uz.miramarket.auth.service.TokenService;
import uz.miramarket.security.oauth2.handler.OAuth2SuccessHandler;
import uz.miramarket.user.domain.Status;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.repository.UserRepository;
import uz.miramarket.wallet.service.WalletService;

import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"app.frontend-url=http://localhost:5173", "app.oauth2.cookie-secure=true"})
@Transactional
class RegistrationTest {
    @Autowired WebApplicationContext context;

    @Autowired OAuth2SuccessHandler handler;
    @Autowired UserRepository users;
    @Autowired WalletService wallets;
    @Autowired EntityManager entityManager;
    @Autowired RefreshTokenRepository refreshTokens;
    @Autowired TokenService tokens;

    private MockMvc mvc;
    private final String username = "test" + UUID.randomUUID().toString().replace("-", "");
    private final String email = username + "@example.org";
    private final String subject = UUID.randomUUID().toString();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private MockHttpServletResponse callback(Boolean verified) throws Exception {
        var principal = mock(OidcUser.class);
        when(principal.getSubject()).thenReturn(subject);
        when(principal.getEmail()).thenReturn(email);
        when(principal.getEmailVerified()).thenReturn(verified);
        var authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(principal);
        var response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);
        return response;
    }

    @Test
    void rejectsUnverifiedEmailAndDoesNotLinkByEmail() throws Exception {
        assertEquals(401, callback(false).getStatus());
        assertEquals(401, callback(null).getStatus());
        User existing = users.save(User.builder().username(username).email(email.toUpperCase()).build());
        var response = callback(true);
        assertEquals(409, response.getStatus());
        assertNull(response.getHeader("Set-Cookie"));
        assertNull(existing.getGoogleId());
        assertTrue(users.findByGoogleId(subject).isEmpty());
    }

    @Test
    void onlyTrustedOriginCanUseCredentialedExchanges() throws Exception {
        String path = "/api/auth/oauth2/login";
        mvc.perform(options(path).header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "X-OAuth-Request"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
        mvc.perform(post(path).header("Origin", "https://untrusted.example")
                        .header("X-OAuth-Request", "true"))
                .andExpect(status().isForbidden());
        mvc.perform(post(path)).andExpect(status().isForbidden());
        mvc.perform(post(path).header("X-OAuth-Request", "false")).andExpect(status().isForbidden());
        mvc.perform(multipart("/api/auth/oauth2/complete-registration")).andExpect(status().isForbidden());
        mvc.perform(post(path).header("X-OAuth-Request", "true")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void blockedAccountCannotExchangeLoginCode() throws Exception {
        User user = users.save(User.builder().username(username).email(email).googleId(subject).build());
        Cookie code = callback(true).getCookie("oauth2_login");
        user.setStatus(Status.BLOCKED);
        mvc.perform(post("/api/auth/oauth2/login").cookie(code).header("X-OAuth-Request", "true"))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginRotatesTokensAndRejectsReplay() throws Exception {
        users.save(User.builder().username(username).email(email).googleId(subject).build());
        var response = callback(true);
        assertEquals("http://localhost:5173/oauth2/callback", response.getRedirectedUrl());
        Cookie code = response.getCookie("oauth2_login");
        assertTrue(code.isHttpOnly());
        assertTrue(code.getSecure());
        assertEquals("/api/auth/oauth2", code.getPath());
        assertEquals(60, code.getMaxAge());
        var login = post("/api/auth/oauth2/login").cookie(code).header("X-OAuth-Request", "true");
        var result = mvc.perform(login).andExpect(status().isOk()).andReturn();
        String original = new ObjectMapper().readTree(result.getResponse().getContentAsByteArray())
                .get("refreshToken").asString();
        mvc.perform(login).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/user/me").header("Authorization", "Bearer " + original))
                .andExpect(status().isUnauthorized());
        var refresh = post("/api/auth/refresh").contentType("application/json")
                .content("{\"refreshToken\":\"" + original + "\"}");
        var rotated = mvc.perform(refresh).andExpect(status().isOk()).andReturn();
        String next = new ObjectMapper().readTree(rotated.getResponse().getContentAsByteArray())
                .get("refreshToken").asString();
        assertNotEquals(original, next);
        mvc.perform(refresh).andExpect(status().isUnauthorized());
        entityManager.clear();
        assertTrue(revoked(next));
    }

    @Test
    void logoutRevokesOnlyOneSessionUntilLogoutAllDevices() throws Exception {
        User user = users.save(User.builder().username(username).email(email).googleId(subject).build());
        var first = tokens.issueTokens(user);
        var second = tokens.issueTokens(user);
        mvc.perform(post("/api/auth/logout").contentType("application/json")
                        .content("{\"refreshToken\":\"" + first.refreshToken() + "\"}"))
                .andExpect(status().isNoContent());
        entityManager.flush();
        entityManager.clear();
        assertTrue(revoked(first.refreshToken()));
        assertFalse(revoked(second.refreshToken()));
        mvc.perform(post("/api/user/security/logout-all-devices")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/user/security/logout-all-devices")
                        .header("Authorization", "Bearer " + second.accessToken()))
                .andExpect(status().isNoContent());
        entityManager.clear();
        assertTrue(revoked(second.refreshToken()));
    }

    private boolean revoked(String token) {
        return refreshTokens.findByTokenHash(tokens.hash(token)).orElseThrow().isRevoked();
    }

    @Test
    void emailClaimedAfterCallbackPreventsRegistration() throws Exception {
        Cookie code = callback(true).getCookie("oauth2_registration");
        users.save(User.builder().username("other" + username).email(email).build());
        mvc.perform(multipart("/api/auth/oauth2/complete-registration")
                        .file(new MockMultipartFile("user", "blob", "application/json",
                                ("{\"username\":\"" + username + "\"}").getBytes(StandardCharsets.UTF_8)))
                        .cookie(code).header("X-OAuth-Request", "true"))
                .andExpect(status().isConflict());
        assertTrue(users.findByGoogleId(subject).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void registerAndReadProfile(boolean withAvatar) throws Exception {
        var response = callback(true);
        assertEquals("http://localhost:5173/complete-registration", response.getRedirectedUrl());
        Cookie code = response.getCookie("oauth2_registration");
        assertTrue(code.isHttpOnly());
        assertTrue(code.getSecure());
        assertEquals("/api/auth/oauth2", code.getPath());
        assertEquals(300, code.getMaxAge());
        String json = """
                {"username":"%s"}
                """.formatted(username);
        var request = multipart("/api/auth/oauth2/complete-registration").file(new MockMultipartFile(
                "user", "blob", "application/json", json.getBytes(StandardCharsets.UTF_8)));
        request.cookie(code).header("X-OAuth-Request", "true");
        if (withAvatar) {
            var bytes = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", bytes);
            request.file(new MockMultipartFile("avatar", "pic.png", "image/png", bytes.toByteArray()));
        }
        var result = mvc.perform(request).andExpect(status().isOk()).andReturn();
        assertEquals(username, users.findByGoogleId(subject).orElseThrow().getUsername());
        assertNotNull(wallets.getByUsername(username));
        mvc.perform(request).andExpect(status().isUnauthorized());
        String token = new ObjectMapper().readTree(result.getResponse().getContentAsByteArray())
                .get("accessToken").asString();
        var profile = mvc.perform(get("/api/user/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value(username)).andReturn();
        if (withAvatar) {
            String avatar = new ObjectMapper().readTree(profile.getResponse().getContentAsByteArray())
                    .get("avatar").asString();
            mvc.perform(get(avatar)).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        }
    }
}
