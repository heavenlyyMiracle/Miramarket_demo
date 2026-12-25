package uz.miramarket.security.oauth2.handler;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import uz.miramarket.security.handler.RestAccessDeniedHandler;

import java.io.IOException;

@RequiredArgsConstructor
public class OAuth2CsrfFilter extends OncePerRequestFilter {
    private final RestAccessDeniedHandler denied;
    private final RequestMatcher exchanges = PathPatternRequestMatcher.withDefaults()
            .matcher(HttpMethod.POST, "/api/auth/oauth2/**");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // Cross-origin requests with this header require a successful CORS preflight.
        if (exchanges.matches(request) && !"true".equals(request.getHeader("X-OAuth-Request"))) {
            denied.handle(request, response, new AccessDeniedException("Missing OAuth request header"));
            return;
        }
        chain.doFilter(request, response);
    }
}
