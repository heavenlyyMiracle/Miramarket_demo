package uz.miramarket.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties("app")
public record OAuth2Properties(String frontendUrl, OAuth2 oauth2) {
    public OAuth2Properties {
        frontendUrl = frontendUrl.replaceFirst("/$", "");
        URI uri = URI.create(frontendUrl);
        if (uri.getHost() == null || uri.getUserInfo() != null || !uri.getPath().isEmpty()
                || uri.getQuery() != null || uri.getFragment() != null
                || !("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))) {
            throw new IllegalArgumentException("FRONTEND_URL must be an HTTP(S) origin");
        }
    }

    public record OAuth2(boolean cookieSecure, Duration registrationTtl, Duration loginTtl) {
        public OAuth2 {
            if (registrationTtl.toSeconds() < 1 || loginTtl.toSeconds() < 1) {
                throw new IllegalArgumentException("OAuth2 TTL must be at least one second");
            }
        }
    }
}
