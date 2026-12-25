package uz.miramarket;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import uz.miramarket.security.jwt.JwtAuthFilter;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MiramarketApplicationTests {

    @Test
    void contextLoads(@Autowired ApplicationContext context, @Autowired SecurityFilterChain chain) {
        assertTrue(context.getBeansOfType(UserDetailsService.class).isEmpty());
        assertTrue(context.getBeansOfType(PasswordEncoder.class).isEmpty());
        assertTrue(chain.getFilters().stream().anyMatch(JwtAuthFilter.class::isInstance));
        assertFalse(chain.getFilters().stream().anyMatch(filter ->
                filter instanceof BasicAuthenticationFilter || filter instanceof UsernamePasswordAuthenticationFilter));
    }
}
