package uz.miramarket.security.oauth2.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import uz.miramarket.auth.exception.InvalidTokenException;
import uz.miramarket.security.oauth2.api.OAuth2RegistrationData;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OAuth2CodeService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String PREFIX = "oauth2:registration:";
    private static final Duration TTL = Duration.ofMinutes(5);

    private static final String LOGIN_PREFIX = "oauth2:login:";
    private static final Duration LOGIN_TTL = Duration.ofSeconds(60);

    public String generateCode(OAuth2RegistrationData data) {

        String code = UUID.randomUUID().toString();

        String value = objectMapper.writeValueAsString(data);

        redisTemplate.opsForValue().set(PREFIX + code, value, TTL);

        return code;
    }

    public OAuth2RegistrationData consumeCode(String code) {

        String val = redisTemplate.opsForValue().getAndDelete(PREFIX + code);

        if (val == null) {
            throw new InvalidTokenException("Invalid token or expired");
        }

        return objectMapper.readValue(val, OAuth2RegistrationData.class);
    }

    public OAuth2RegistrationData getData(String code) {

        String value = redisTemplate.opsForValue()
                .get(PREFIX + code);

        if (value == null) {
            throw new InvalidTokenException("Invalid or expired code");
        }

        return objectMapper.readValue(value, OAuth2RegistrationData.class);
    }

    public String generateLoginCode(String googleId) {

        String code = UUID.randomUUID().toString();

        redisTemplate.opsForValue()
                .set(LOGIN_PREFIX + code, googleId, LOGIN_TTL);

        return code;
    }

    public String consumeLoginCode(String code) {

        String googleId = redisTemplate.opsForValue()
                .getAndDelete(LOGIN_PREFIX + code);

        if (googleId == null) {
            throw new InvalidTokenException("Invalid or expired code");
        }

        return googleId;
    }
}
