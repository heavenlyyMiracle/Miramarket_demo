package uz.miramarket.wallet.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import uz.miramarket.wallet.domain.Wallet;

import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {



    @Query("from Wallet w where w.owner.username =:username")
    Optional<Wallet> findWalletByUsername(String username);



    @Query("from Wallet w where w.owner.id =:userId")
    Optional<Wallet> findWalletByUserId(String userId);



}
