package uz.miramarket.payment.interfaces;

import uz.miramarket.payment.api.WithdrawalProviderRequest;
import uz.miramarket.payment.api.WithdrawalProviderResponse;
import uz.miramarket.payment.api.WithdrawalRequest;
import uz.miramarket.payment.api.WithdrawalResponse;
import uz.miramarket.payment.domain.PaymentProviderType;

public interface WithdrawalProvider {

    PaymentProviderType getType();

    WithdrawalProviderResponse withdraw(WithdrawalProviderRequest request);


}
