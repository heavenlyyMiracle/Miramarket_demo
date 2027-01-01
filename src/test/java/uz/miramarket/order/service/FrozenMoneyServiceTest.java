package uz.miramarket.order.service;

import org.junit.jupiter.api.Test;
import uz.miramarket.common.exception.FrozenMoneyConflictException;
import uz.miramarket.common.exception.FrozenMoneyNotFoundException;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FrozenMoneyServiceTest {
    private final FrozenMoneyRepository repository = mock(FrozenMoneyRepository.class);
    private final WalletService wallets = mock(WalletService.class);
    private final FrozenMoneyService service = new FrozenMoneyService(repository, wallets);

    @Test
    void cannotReleaseDuringDisputeOrBeforeScheduledDate() {
        var order = Order.builder().status(OrderStatus.DISPUTED).build();
        var funds = FrozenMoney.builder().order(order).status(FrozenMoneyStatus.HELD)
                .releaseAt(Instant.now().minusSeconds(60)).build();
        when(repository.findLockedById(1L)).thenReturn(Optional.of(funds));
        assertThrows(FrozenMoneyConflictException.class, () -> service.release(1L));
        order.setStatus(OrderStatus.COMPLETED);
        funds.setReleaseAt(Instant.now().plusSeconds(60));
        assertThrows(FrozenMoneyConflictException.class, () -> service.release(1L));
        assertEquals(FrozenMoneyStatus.HELD, funds.getStatus());
        verifyNoInteractions(wallets);
    }

    @Test
    void refundsFullAmountToBuyerOnlyOnce() {
        User buyer = User.builder().username("buyer").build();
        Order order = Order.builder().buyer(buyer).commissionAmount(new BigDecimal("500.00")).build();
        BigDecimal amount = new BigDecimal("10000.00");
        FrozenMoney funds = FrozenMoney.builder().order(order).amount(amount)
                .status(FrozenMoneyStatus.HELD).build();
        when(repository.findByOrder_Id(1L)).thenReturn(Optional.of(funds));
        when(wallets.getByUsername("buyer")).thenReturn(Wallet.builder().id(7L).build());

        service.refund(1L);

        assertEquals(FrozenMoneyStatus.REFUNDED, funds.getStatus());
        assertNotNull(funds.getProcessedAt());
        assertThrows(FrozenMoneyConflictException.class, () -> service.refund(1L));
        verify(wallets).credit(7L, amount);
    }

    @Test
    void cancellingDisputedCompletedOrderClearsScheduledPayout() {
        var order = Order.builder().buyer(User.builder().username("buyer").build()).status(OrderStatus.DISPUTED).build();
        var funds = FrozenMoney.builder().order(order).amount(BigDecimal.TEN).status(FrozenMoneyStatus.HELD)
                .releaseAt(Instant.now().plusSeconds(60)).build();
        when(repository.findLockedByOrder(order)).thenReturn(Optional.of(funds));
        when(wallets.getByUsername("buyer")).thenReturn(Wallet.builder().id(7L).build());

        service.settleDispute(order, DisputeDecision.CANCEL);

        assertNull(funds.getReleaseAt());
        assertEquals(FrozenMoneyStatus.REFUNDED, funds.getStatus());
        verify(wallets).credit(7L, BigDecimal.TEN);
    }

    @Test
    void rejectsReleasedFunds() {
        FrozenMoney funds = FrozenMoney.builder().status(FrozenMoneyStatus.RELEASED).build();
        when(repository.findByOrder_Id(1L)).thenReturn(Optional.of(funds));

        assertThrows(FrozenMoneyConflictException.class, () -> service.refund(1L));
        verifyNoInteractions(wallets);
    }

    @Test
    void rejectsMissingFunds() {
        when(repository.findByOrder_Id(1L)).thenReturn(Optional.empty());

        assertThrows(FrozenMoneyNotFoundException.class, () -> service.refund(1L));
        verifyNoInteractions(wallets);
    }
}
