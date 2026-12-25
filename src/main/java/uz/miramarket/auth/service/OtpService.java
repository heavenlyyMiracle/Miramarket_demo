package uz.miramarket.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.auth.exception.InvalidTokenException;
import uz.miramarket.notification.event.OtpGeneratedEvent;
import uz.miramarket.notification.service.EmailService;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class OtpService {

    private final StringRedisTemplate redisTemplate;

    private final ApplicationEventPublisher eventPublisher;
    @Value("${opt.secret}")
    private String optSecret;

    private final SecureRandom secureRandom = new SecureRandom();

    private static final String OTP_PREFIX = "otp:email:";
    private static final String COOLDOWN_PREFIX = "otp:cooldown:";
    private static final String ATTEMPTS_PREFIX = "otp:attempts:";

    private static final Duration OTP_TTL = Duration.ofMinutes(5);
    private static final Duration COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_ATTEMPTS = 5;

    private static final RedisScript<Long> VERIFY_SCRIPT =
            RedisScript.of("""
            local hash = redis.call('GET', KEYS[1])
            
            if not hash then
                return 0
            end

            local attempts = tonumber(redis.call('GET', KEYS[2]) or '0')

            if attempts >= tonumber(ARGV[2]) then
                return -1
            end

            if hash == ARGV[1] then
                redis.call('DEL', KEYS[1], KEYS[2])
                return 1
            end

            attempts = redis.call('INCR', KEYS[2])

            if attempts == 1 then
                redis.call('EXPIRE', KEYS[2], ARGV[3])
            end

            if attempts >= tonumber(ARGV[2]) then
                return -1
            end

            return 0
            """, Long.class);

    private String generateOtp() {
        return String.format(Locale.ROOT, "%06d",
                secureRandom.nextInt(1_000_000));
    }


    public void sendOtp(String email) {

        email = email.trim().toLowerCase(Locale.ROOT);

        Boolean allowed = redisTemplate.opsForValue()
                .setIfAbsent(COOLDOWN_PREFIX + email, "1", COOLDOWN);

        if (!Boolean.TRUE.equals(allowed)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait before requesting another code"
            );
        }

        String code = generateOtp();

        String hash = hashOtp(email, code);

        redisTemplate.opsForValue()
                .set(OTP_PREFIX + email, hash, OTP_TTL);

        eventPublisher.publishEvent(
                new OtpGeneratedEvent(email, code)
        );
    }


    private String hashOtp(String email, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec key = new SecretKeySpec(
                    Base64.getDecoder().decode(optSecret),
                    "HmacSHA256"
            );

            mac.init(key);

            byte[] hash = mac.doFinal(
                    (email + ":" + code).getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to hash OTP", e);
        }
    }


    public void verifyOtp(String email, String code) {

        email = email.trim().toLowerCase(Locale.ROOT);

        String hash = hashOtp(email, code);

        Long result = redisTemplate.execute(
                VERIFY_SCRIPT,
                List.of(
                        OTP_PREFIX + email,
                        ATTEMPTS_PREFIX + email
                ),
                hash,
                String.valueOf(MAX_ATTEMPTS),
                String.valueOf(OTP_TTL.toSeconds())
        );

        if (Long.valueOf(-1).equals(result)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many attempts"
            );
        }

        if (!Long.valueOf(1).equals(result)) {
            throw new InvalidTokenException(
                    "Invalid or expired OTP"
            );
        }
    }




}