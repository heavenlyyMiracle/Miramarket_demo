package uz.miramarket.payment.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import uz.miramarket.payment.domain.Withdrawal;
import uz.miramarket.payment.domain.WithdrawalStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WithdrawalRepository extends JpaRepository<Withdrawal, UUID> {

    Optional<Withdrawal> findByWalletIdAndIdempotencyKey(Long id, UUID idempotencyKey);

    Page<Withdrawal> findByWalletIdOrderByCreatedAtDesc(Long walletId, Pageable pageable);

    Page<Withdrawal> findWithdrawalByStatusOrderByCreatedAtDesc(WithdrawalStatus status, Pageable pageable);


}