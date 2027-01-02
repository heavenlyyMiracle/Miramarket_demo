package uz.miramarket.payment.service;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.payment.api.WithdrawalRequest;
import uz.miramarket.payment.api.WithdrawalResponse;
import uz.miramarket.payment.domain.Withdrawal;
import uz.miramarket.payment.domain.WithdrawalStatus;
import uz.miramarket.payment.exception.IdempotencyConflictException;
import uz.miramarket.payment.repository.WithdrawalRepository;
import uz.miramarket.wallet.domain.Wallet;
import uz.miramarket.wallet.service.WalletService;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WithdrawalService {


    private final WalletService walletService;
    private final WithdrawalRepository withdrawalRepository;

    @Transactional
    public WithdrawalResponse create(WithdrawalRequest request, UUID idempotencyKey, Authentication authentication) {


        Wallet wallet = walletService.getByUsername(authentication.getName());

        Optional<Withdrawal> optionalWithdrawal = withdrawalRepository.findByWalletIdAndIdempotencyKey(wallet.getId(), idempotencyKey);


        if (optionalWithdrawal.isPresent()) {

            Withdrawal withdrawal = optionalWithdrawal.get();
            if (withdrawal.getAmount().compareTo(request.amount()) != 0) {
                throw new IdempotencyConflictException("This idempotency key has already been used");
            }

            return toResponse(withdrawal);
        }


        Withdrawal withdrawal = Withdrawal.builder()
                .amount(request.amount())
                .currency("UZS")
                .idempotencyKey(idempotencyKey)
                .wallet(wallet)
                .build();
        try {
            withdrawalRepository.saveAndFlush(withdrawal);
        } catch (DataIntegrityViolationException e) {
            if (isIdempotencyConflict(e)) {
                throw new IdempotencyConflictException("This idempotency key has already been used");
            }
            throw e;
        }
        walletService.debit(wallet.getId(), request.amount());

        return toResponse(withdrawal);
    }


    private boolean isIdempotencyConflict(Throwable throwable) {

        while (throwable != null) {
            if (throwable instanceof ConstraintViolationException e) {
                return "uk_withdrawal_wallet_idempotency".equals(e.getConstraintName());
            }
            throwable = throwable.getCause();
        }
        return false;
    }

    @Transactional(readOnly = true)
    public Page<WithdrawalResponse> getMyWithdrawals(Authentication authentication, Pageable pageable) {

        Wallet wallet = walletService.getByUsername(authentication.getName());

        Page<Withdrawal> withdrawalPage = withdrawalRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId(), pageable);

        return withdrawalPage.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<WithdrawalResponse> getByStatus(Pageable pageable, WithdrawalStatus status) {

        Page<Withdrawal> withdrawalPage = withdrawalRepository.findWithdrawalByStatusOrderByCreatedAtDesc(status, pageable);
        return withdrawalPage.map(this::toResponse);
    }

    @Transactional(readOnly = true)





    private WithdrawalResponse toResponse(Withdrawal withdrawal) {
        return new WithdrawalResponse(withdrawal.getId(), withdrawal.getAmount(), withdrawal.getCurrency(), withdrawal.getStatus(), withdrawal.getCreatedAt(), withdrawal.getProcessedAt());
    }




}
