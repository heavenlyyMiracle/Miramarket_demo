package uz.miramarket.payment.provider;

import com.stripe.StripeClient;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.miramarket.payment.api.PaymentRequest;
import uz.miramarket.payment.api.PaymentResponse;
import uz.miramarket.payment.domain.PaymentProviderType;
import uz.miramarket.payment.exception.PaymentProviderException;
import uz.miramarket.payment.interfaces.PaymentProvider;
import org.springframework.beans.factory.annotation.Value;
import com.stripe.model.checkout.Session;
import com.stripe.exception.StripeException;

import java.util.Locale;

@Component
@RequiredArgsConstructor
public class StripePaymentProvider implements PaymentProvider {

    private final StripeClient stripeClient;
    @Value("${stripe.success-url}")
    private String successUrl;

    @Value("${stripe.cancel-url}")
    private String cancelUrl;


    @Override
    public PaymentProviderType getType() {
        return PaymentProviderType.STRIPE;
    }

    @Override
    public PaymentResponse createPayment(PaymentRequest request) {

        SessionCreateParams.Builder builder = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl)
                .putMetadata("paymentId", request.paymentId().toString())
                .addLineItem(createLineItem(request));

        RequestOptions options = RequestOptions.builder()
                .setIdempotencyKey(request.paymentId().toString())
                .build();



        try {
            Session session = stripeClient
                    .v1()
                    .checkout()
                    .sessions()
                    .create(builder.build(), options);

            return new PaymentResponse(
                    session.getId(),
                    session.getUrl()
                    );

        }catch (StripeException e){
            throw new PaymentProviderException("Failed to create payment session");
        }
    }



    private SessionCreateParams.LineItem createLineItem(PaymentRequest request) {
        return SessionCreateParams.LineItem.builder()
                .setQuantity(1L)
                .setPriceData(
                        SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(request.currency().toLowerCase(Locale.ROOT))
                                .setUnitAmount(
                                        request.amount()
                                                .movePointRight(2)
                                                .longValueExact()
                                )
                                .setProductData(
                                        SessionCreateParams.LineItem.PriceData
                                                .ProductData.builder()
                                                .setName("MiraPay Deposit")
                                                .build()
                                )
                                .build()
                )
                .build();
    }




}
