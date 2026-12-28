package uz.miramarket.order.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import uz.miramarket.common.exception.FrozenMoneyConflictException;
import uz.miramarket.order.domain.FrozenMoney;
import uz.miramarket.order.domain.FrozenMoneyStatus;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.order.repository.FrozenMoneyRepository;
import uz.miramarket.order.service.FrozenMoneyService;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class FrozenMoneyScheduler {

    private final FrozenMoneyRepository frozenMoneyRepository;
    private final FrozenMoneyService frozenMoneyService;


    @Scheduled(fixedDelay = 60000)
    public void releaseExpiredFunds() {

        List<FrozenMoney> frozenMonies = frozenMoneyRepository.findTop100ByStatusAndReleaseAtLessThanEqualAndOrder_StatusOrderByReleaseAtAsc(FrozenMoneyStatus.HELD, Instant.now(), OrderStatus.COMPLETED);


        frozenMonies
                .parallelStream()
                .filter( frozenMoney -> frozenMoney.getStatus().equals(FrozenMoneyStatus.HELD) )
                .forEach( frozenMoney -> {
                   try {
                       frozenMoneyService.release(frozenMoney.getId());
                   } catch (Exception e) {
                       throw new FrozenMoneyConflictException("Frozen money conflict");
                   }
                });

    }




}
