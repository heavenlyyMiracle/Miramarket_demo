package uz.miramarket.miramarket.security.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import uz.miramarket.miramarket.common.exception.exceptions.InvalidTokenException;
import uz.miramarket.miramarket.security.handler.RestAuthenticationEntryPoint;

import java.io.IOException;
import java.util.List;

@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {


    private final JwtService jwtService;
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;



    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {


        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {

            String token = header.substring(7);

            try {

                TokenData tokenData = jwtService.extractData(token);
                if ("access".equals(tokenData.type())) {

                    String username = tokenData.username();
                    var role = List.of(new SimpleGrantedAuthority(tokenData.role()));

                    var authentication =  new UsernamePasswordAuthenticationToken(username, null, role);
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                }

            } catch (InvalidTokenException e) {
                SecurityContextHolder.clearContext();
                restAuthenticationEntryPoint.commence(request, response,
                        new BadCredentialsException("Invalid token", e));
                return;
            }

        }

        filterChain.doFilter(request, response);



    }
}
