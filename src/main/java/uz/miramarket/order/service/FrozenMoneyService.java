package uz.miramarket.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.common.exception.FrozenMoneyConflictException;
import uz.miramarket.common.exception.FrozenMoneyNotFoundException;
import uz.miramarket.order.domain.FrozenMoney;
import uz.miramarket.order.domain.FrozenMoneyStatus;
import uz.miramarket.order.domain.Order;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.order.repository.FrozenMoneyRepository;
import uz.miramarket.user.domain.User;
import uz.miramarket.wallet.domain.Wallet;
import uz.miramarket.wallet.service.WalletService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FrozenMoneyService {


    private final FrozenMoneyRepository frozenMoneyRepository;
    private final WalletService walletService;


    @Transactional(readOnly = true)
    public FrozenMoney getFrozenMoney(Order order) {
        Optional<FrozenMoney> fm = frozenMoneyRepository.findByOrder(order);
        return fm.orElseThrow(() -> new FrozenMoneyNotFoundException("Frozen money not found"));
    }



    @Transactional
    public void freeze(Order order ) {

        FrozenMoney fm = FrozenMoney.builder()
                .order(order)
                .amount(order.getTotalPrice())
                .status(FrozenMoneyStatus.HELD)
                .build();

        frozenMoneyRepository.save(fm);

    }

    @Transactional
    public void release(Long frozenMoneyId) {


        FrozenMoney fm = frozenMoneyRepository.findById(frozenMoneyId).orElseThrow(() -> new FrozenMoneyNotFoundException("Frozen money not found"));

        if (fm.getStatus() != FrozenMoneyStatus.HELD) {
            throw new FrozenMoneyConflictException("Frozen money conflict");
        }

        Order order = fm.getOrder();
        if (order.getStatus() != OrderStatus.COMPLETED || fm.getReleaseAt() == null
                || fm.getReleaseAt().isAfter(Instant.now())) {
            throw new FrozenMoneyConflictException("Funds are not due for release");
        }

        BigDecimal amount = fm.getAmount().subtract(order.getCommissionAmount());


        Wallet sellersWallet = walletService.getByUsername(order.getSeller().getUsername());

        walletService.credit(sellersWallet.getId(), amount);

        fm.setStatus(FrozenMoneyStatus.RELEASED);

        fm.setProcessedAt(Instant.now());

    }


    @Transactional
    public void refund(Long orderId) {
        FrozenMoney frozenMoney = frozenMoneyRepository.findByOrder_Id(orderId)
                .orElseThrow(() -> new FrozenMoneyNotFoundException("Frozen money not found"));

        if (frozenMoney.getStatus() != FrozenMoneyStatus.HELD) {
            throw new FrozenMoneyConflictException("Only held funds can be refunded");
        }

        User buyer = frozenMoney.getOrder().getBuyer();
        Wallet buyersWallet = walletService.getByUsername(buyer.getUsername());
        walletService.credit(buyersWallet.getId(), frozenMoney.getAmount());

        frozenMoney.setStatus(FrozenMoneyStatus.REFUNDED);
        frozenMoney.setProcessedAt(Instant.now());
    }




    @Transactional(readOnly = true)
    public BigDecimal getFrozenMoney( String sellerId ) {
        return frozenMoneyRepository.sumAmountBySellerIdAndStatus(sellerId, FrozenMoneyStatus.HELD);
    }

    @Transactional(readOnly = true)
    public BigDecimal getRefusedMoney( String sellerId ) {
        return frozenMoneyRepository.sumAmountBySellerIdAndStatus(sellerId, FrozenMoneyStatus.REFUNDED);
    }

    @Transactional(readOnly = true)
    public BigDecimal getEarnedMoney( String sellerId ) {
        return frozenMoneyRepository.sumAmountBySellerIdAndStatus(sellerId, FrozenMoneyStatus.RELEASED);
    }


    @Transactional
    public void scheduleRelease(Order order) {

        FrozenMoney frozenMoney = getFrozenMoney(order);

        if (frozenMoney.getStatus() != FrozenMoneyStatus.HELD) {
            throw new FrozenMoneyConflictException("Funds are not held");
        }

        if (frozenMoney.getReleaseAt() != null) {
            throw new FrozenMoneyConflictException("Release already scheduled");
        }

        frozenMoney.setReleaseAt(Instant.now().plus( 7, ChronoUnit.DAYS ));



    }









}
