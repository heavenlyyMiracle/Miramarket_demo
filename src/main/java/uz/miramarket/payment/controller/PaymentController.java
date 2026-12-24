package uz.miramarket.payment.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.payment.api.DepositRequest;
import uz.miramarket.payment.api.PaymentResponse;
import uz.miramarket.payment.service.PaymentService;
import uz.miramarket.wallet.domain.Wallet;
import uz.miramarket.wallet.service.WalletService;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {


    private final WalletService walletService;
    private final PaymentService paymentService;

    @PostMapping("/deposit")
    public ResponseEntity<PaymentResponse> deposit(@Valid @RequestBody DepositRequest request,
                                                   @RequestHeader("Idempotency-Key") UUID idempotencyKey,
                                                   Authentication authentication) {

        Wallet wallet = walletService.getByUsername(authentication.getName());

        return ResponseEntity.ok(paymentService.deposit(
                wallet,
                request,
                idempotencyKey
        ));
    }








}
