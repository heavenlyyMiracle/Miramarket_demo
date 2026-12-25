package uz.miramarket.security.oauth2.handler;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import uz.miramarket.security.config.OAuth2Properties;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class OAuth2Cookies {
    public static final String REGISTRATION = "oauth2_registration";
    public static final String LOGIN = "oauth2_login";

    private final OAuth2Properties properties;

    public String create(String name, String code, Duration ttl) {
        return ResponseCookie.from(name, code)
                .httpOnly(true)
                .secure(properties.oauth2().cookieSecure())
                .sameSite("Lax")
                .path("/api/auth/oauth2")
                .maxAge(ttl)
                .build().toString();
    }

    public String clear(String name) {
        return create(name, "", Duration.ZERO);
    }
}
