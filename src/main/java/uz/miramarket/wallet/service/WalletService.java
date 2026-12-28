package uz.miramarket.wallet.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.common.exception.InsufficientBalanceException;
import uz.miramarket.order.domain.FrozenMoneyStatus;
import uz.miramarket.order.repository.FrozenMoneyRepository;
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
    private final FrozenMoneyRepository frozenMoneyRepository;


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
    public void credit(Long walletId, BigDecimal amount) {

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
    public void debit(Long walletId, BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Invalid amount");
        }

        int decrementBalance = walletRepository.decrementBalance(walletId, amount);

        if (decrementBalance == 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }


    }


    private WalletResponse toResponse(Wallet wallet) {
        BigDecimal held = frozenMoneyRepository.sumAmountBySellerIdAndStatus(
                wallet.getOwner().getId(), FrozenMoneyStatus.HELD
        );
        return new WalletResponse(wallet.getBalance(), held);
    }

}
