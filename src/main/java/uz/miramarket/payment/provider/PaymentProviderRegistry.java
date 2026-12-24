package uz.miramarket.payment.provider;

import org.springframework.stereotype.Component;
import uz.miramarket.payment.domain.PaymentProviderType;
import uz.miramarket.payment.interfaces.PaymentProvider;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PaymentProviderRegistry {


    private final Map<PaymentProviderType, PaymentProvider> providers;

    public PaymentProviderRegistry(List<PaymentProvider> providers) {
        this.providers = providers.stream()
                .collect(Collectors.toUnmodifiableMap(
                        PaymentProvider::getType,
                        Function.identity()
                ));
    }


    public PaymentProvider getProvider(PaymentProviderType type) {
        return Optional.ofNullable(providers.get(type))
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Unsupported payment provider: " + type
                        )
                );
    }





}
