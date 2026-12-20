package uz.miramarket.miramarket.catalog.game.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.miramarket.catalog.game.dto.GameDetailsResponse;
import uz.miramarket.miramarket.catalog.game.dto.GameRequest;
import uz.miramarket.miramarket.catalog.game.dto.GameResponse;
import uz.miramarket.miramarket.catalog.game.service.GameService;

@RestController
@RequestMapping("/api/admin/game")
public class AdminGameController {


    private final GameService gameService;

    public AdminGameController(GameService gameService) {
        this.gameService = gameService;
    }

    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GameDetailsResponse> createGame(
            @Valid @RequestPart GameRequest gameRequest,
            @RequestPart MultipartFile gameImage
            ){
        return ResponseEntity.status(HttpStatus.CREATED).body(gameService.create(gameRequest, gameImage));
    }


    @PostMapping("/{id}/activate")
    public ResponseEntity<GameDetailsResponse> activateGame(@PathVariable Long id){
        return ResponseEntity.ok(gameService.changeStatus(id, true));
    }


    @PostMapping("/{id}/deactivate")
    public ResponseEntity<GameDetailsResponse> deactivateGame(@PathVariable Long id){
        return ResponseEntity.ok(gameService.changeStatus(id, false));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GameDetailsResponse> getGame(@PathVariable Long id){
        return ResponseEntity.ok(gameService.getById(id));
    }
}
