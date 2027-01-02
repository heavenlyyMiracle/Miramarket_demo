package uz.miramarket.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.common.exception.FrozenMoneyConflictException;
import uz.miramarket.common.exception.FrozenMoneyNotFoundException;
import uz.miramarket.listing.service.ListingService;
import uz.miramarket.order.domain.DisputeDecision;
import uz.miramarket.order.domain.FrozenMoney;
import uz.miramarket.order.domain.FrozenMoneyStatus;
import uz.miramarket.order.domain.Order;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.order.repository.FrozenMoneyRepository;
import uz.miramarket.user.domain.User;
import uz.miramarket.wallet.domain.Wallet;
import uz.miramarket.wallet.service.WalletService;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FrozenMoneyService {


    private final FrozenMoneyRepository frozenMoneyRepository;
    private final WalletService walletService;
    private final ListingService listingService;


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


        FrozenMoney fm = frozenMoneyRepository.findLockedById(frozenMoneyId)
                .orElseThrow(() -> new FrozenMoneyNotFoundException("Frozen money not found"));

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

        refund(frozenMoney);
    }

    private void refund(FrozenMoney frozenMoney) {
        if (frozenMoney.getStatus() != FrozenMoneyStatus.HELD) {
            throw new FrozenMoneyConflictException("Only held funds can be refunded");
        }

        Order order = frozenMoney.getOrder();

        listingService.restoreQuantity(order.getListing().getId(), order.getQuantity());

        User buyer = order.getBuyer();
        Wallet buyersWallet = walletService.getByUsername(buyer.getUsername());
        walletService.credit(buyersWallet.getId(), frozenMoney.getAmount());

        frozenMoney.setReleaseAt(null);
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


    @Transactional(readOnly = true)
    public Page<FrozenMoney> disputedOrders(String admin, Pageable pageable) {
        return frozenMoneyRepository.findForReview(admin, pageable);
    }

    // The scheduler locks the same row before checking the order status.
    @Transactional
    public FrozenMoney lockForDispute(Order order) {
        return frozenMoneyRepository.findLockedByOrder(order)
                .orElseThrow(() -> new FrozenMoneyNotFoundException("Frozen money not found"));
    }

    @Transactional
    public void settleDispute(Order order, DisputeDecision decision) {
        FrozenMoney funds = lockForDispute(order);
        switch (funds.getStatus()) {
            case REFUNDED -> {
                if (decision != DisputeDecision.CANCEL) {
                    throw new FrozenMoneyConflictException("Buyer already refunded");
                }
            }
            case RELEASED -> {
                if (decision != DisputeDecision.COMPLETE) {
                    throw new FrozenMoneyConflictException("Seller already paid");
                }
            }
            case HELD -> {
                if (decision == DisputeDecision.CANCEL) {
                    refund(funds);
                } else if (funds.getReleaseAt() == null) {
                    scheduleRelease(funds);
                }
            }
        }
    }

    @Transactional
    public void scheduleRelease(Order order) {

        scheduleRelease(getFrozenMoney(order));
    }

    private void scheduleRelease(FrozenMoney frozenMoney) {
        if (frozenMoney.getStatus() != FrozenMoneyStatus.HELD) {
            throw new FrozenMoneyConflictException("Funds are not held");
        }

        if (frozenMoney.getReleaseAt() != null) {
            throw new FrozenMoneyConflictException("Release already scheduled");
        }

        frozenMoney.setReleaseAt(Instant.now().plus(7, ChronoUnit.DAYS));
    }
}
