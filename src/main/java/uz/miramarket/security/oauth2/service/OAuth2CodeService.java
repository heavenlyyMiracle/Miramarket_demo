package uz.miramarket.security.oauth2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;
import uz.miramarket.auth.exception.InvalidTokenException;
import uz.miramarket.security.config.OAuth2Properties;
import uz.miramarket.security.oauth2.api.OAuth2RegistrationData;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2CodeService {

    private static final String PREFIX = "oauth2:registration:";
    private static final String LOGIN_PREFIX = "oauth2:login:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final OAuth2Properties properties;
    private final JdbcTemplate jdbc;

    public String generateCode(OAuth2RegistrationData data) {
        String code = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(PREFIX + code, objectMapper.writeValueAsString(data),
                properties.oauth2().registrationTtl());
        return code;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public OAuth2RegistrationData reserveRegistration(String code) {
        if (code == null || code.isBlank()) throw new InvalidTokenException();
        String key = PREFIX + code;
        // Serialize retries across instances without changing Redis data or its expiry.
        jdbc.queryForObject("select pg_advisory_xact_lock(hashtextextended(?, 0))", Object.class, key);
        String value = redisTemplate.opsForValue().get(key);
        if (value == null) throw new InvalidTokenException();

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    redisTemplate.opsForValue().getAndDelete(key);
                } catch (DataAccessException ex) {
                    // The committed Google ID prevents replay until the key expires.
                    log.warn("Could not clear committed registration code", ex);
                }
            }
        });
        return objectMapper.readValue(value, OAuth2RegistrationData.class);
    }

    public String generateLoginCode(String googleId) {
        String code = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(LOGIN_PREFIX + code, googleId, properties.oauth2().loginTtl());
        return code;
    }

    public String consumeLoginCode(String code) {
        if (code == null || code.isBlank()) throw new InvalidTokenException();
        String googleId = redisTemplate.opsForValue().getAndDelete(LOGIN_PREFIX + code);
        if (googleId == null) throw new InvalidTokenException();
        return googleId;
    }
}
