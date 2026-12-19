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
    @Query("""
    UPDATE RefreshToken t
    SET t.revoked = true,
        t.version = t.version + 1
    WHERE t.username = :username
      AND t.revoked = false
""")
    void revokeAllByUsername(String username);

}