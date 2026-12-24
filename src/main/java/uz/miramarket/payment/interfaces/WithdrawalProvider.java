package uz.miramarket.payment.interfaces;

import uz.miramarket.payment.api.WithdrawalRequest;
import uz.miramarket.payment.api.WithdrawalResponse;
import uz.miramarket.payment.domain.PaymentProviderType;

public interface WithdrawalProvider {

    PaymentProviderType getType();

    WithdrawalResponse withdraw(WithdrawalRequest request);


}
