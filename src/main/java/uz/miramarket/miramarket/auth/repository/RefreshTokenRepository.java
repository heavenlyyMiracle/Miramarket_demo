package uz.miramarket.miramarket.auth.repository;

import uz.miramarket.miramarket.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update RefreshToken t set t.revoked = true where t.username = :username")
    void revokeAllByUsername(String username);

    @Modifying
    void deleteByExpiresAtBefore(Instant time);
}