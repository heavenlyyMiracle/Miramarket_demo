package uz.miramarket.wallet.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.miramarket.wallet.domain.Wallet;

import java.math.BigDecimal;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {



    @Query("from Wallet w where w.owner.username =:username")
    Optional<Wallet> findWalletByUsername(String username);



    @Query("from Wallet w where w.owner.id =:userId")
    Optional<Wallet> findWalletByUserId(String userId);


    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Wallet w
        SET w.balance = w.balance + :amount,
            w.version = w.version + 1
        WHERE w.id = :walletId
        """)
    int incrementBalance(
            @Param("walletId") Long walletId,
            @Param("amount") BigDecimal amount
    );


}
