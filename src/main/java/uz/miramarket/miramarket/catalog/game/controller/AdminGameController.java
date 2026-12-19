package uz.miramarket.miramarket.catalog.game.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.miramarket.miramarket.catalog.game.dto.GameRequest;

@RestController
@RequestMapping("/api/admin/game")
public class AdminGameController {


    @PostMapping("/create")
    public ResponseEntity<GameRequest> createGame( @Valid @RequestBody GameRequest gameRequest){



        return ResponseEntity.status(HttpStatus.CREATED).body(gameRequest);
    }




}
