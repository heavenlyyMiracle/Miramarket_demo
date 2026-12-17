package uz.miramarket.miramarket.security.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {


    private final JwtService jwtService;


    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {


        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {

            String token = header.substring(7);


            if (jwtService.isValidToken(token)) {

                TokenData tokenData = jwtService.extractData(token);

                String type = tokenData.type();

                if ("access".equals(type)) {

                    String username = tokenData.username();
                    String role = tokenData.role();

                    List<SimpleGrantedAuthority> roles = List.of(new SimpleGrantedAuthority(role));

                    var auth = new UsernamePasswordAuthenticationToken(username, null, roles);

                    SecurityContextHolder.getContext().setAuthentication(auth);

                }

            }

        }

        filterChain.doFilter(request, response);



    }
}
