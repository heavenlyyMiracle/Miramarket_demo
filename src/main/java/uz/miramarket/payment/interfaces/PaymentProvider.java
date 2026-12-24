package uz.miramarket.payment.interfaces;

import uz.miramarket.payment.api.PaymentRequest;
import uz.miramarket.payment.api.PaymentResponse;
import uz.miramarket.payment.domain.PaymentProviderType;

public interface PaymentProvider {


    PaymentProviderType getType();

    PaymentResponse createPayment(PaymentRequest request);



}
