package uz.miramarket.wallet.api;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.miramarket.wallet.service.WalletService;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {


    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping("/balance")
    public ResponseEntity<WalletResponse> balance(Authentication authentication) {


        WalletResponse balance = walletService.getBalance(authentication.getName());

        return ResponseEntity.ok(balance);
    }




}
