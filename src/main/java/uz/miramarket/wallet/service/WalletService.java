package uz.miramarket.wallet.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.user.domain.User;
import uz.miramarket.wallet.api.WalletResponse;
import uz.miramarket.wallet.domain.Wallet;
import uz.miramarket.wallet.exception.WalletNotFoundException;
import uz.miramarket.wallet.repository.WalletRepository;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class WalletService {


    private final WalletRepository walletRepository;


    @Transactional(readOnly = true)
    public Wallet getByUsername(String username) {

        Optional<Wallet> walletByUsername = walletRepository.findWalletByUsername(username);

        return walletByUsername.orElseThrow(() -> new WalletNotFoundException("Wallet with username " + username + " not found"));
    }



    public void createWallet(User owner) {

        Wallet wallet = Wallet.builder()
                .owner(owner)
                .build();

        walletRepository.save(wallet);
    }

    @Transactional(readOnly = true)
    public WalletResponse getBalance(String username) {

        Optional<Wallet> optionalWallet = walletRepository.findWalletByUsername(username);

        Wallet wallet = optionalWallet.orElseThrow(() -> new WalletNotFoundException("Wallet not found"));

        return toResponse(wallet);
    }


    @Transactional
    public void deposit(Long walletId, BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Invalid amount");
        }

        int updated = walletRepository.incrementBalance(
                walletId, amount
        );

        if (updated == 0) {
            throw new WalletNotFoundException("Wallet not found");
        }
    }


    @Transactional
    public void withdraw(String userId, BigDecimal amount) {
        Optional<Wallet> optionalWallet = walletRepository.findWalletByUserId(userId);
        Wallet wallet = optionalWallet.orElseThrow(() -> new WalletNotFoundException("Wallet not found"));
        wallet.setBalance(wallet.getBalance().subtract(amount));
    }


    @Retryable(
            includes = OptimisticLockingFailureException.class,
            maxRetries = 2,
            delay = 100
    )
    @Transactional
    public void credit(String userId, BigDecimal amount) {
        Optional<Wallet> optionalWallet = walletRepository.findWalletByUserId(userId);
        Wallet wallet = optionalWallet.orElseThrow(() -> new WalletNotFoundException("Wallet not found"));
        wallet.setBalance(wallet.getBalance().add(amount));
    }



    private WalletResponse toResponse(Wallet wallet) {
        return new WalletResponse(wallet.getBalance(), BigDecimal.ZERO);
    }






}
