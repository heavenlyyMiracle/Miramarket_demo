package uz.miramarket.miramarket.catalog.game.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.miramarket.miramarket.catalog.game.dto.GameResponse;
import uz.miramarket.miramarket.catalog.game.service.GameService;
import uz.miramarket.miramarket.common.dto.PageResponse;

@RestController
@RequestMapping("/api/games")
@RequiredArgsConstructor
public class GameController {

    private final GameService gameService;

    @GetMapping
    public ResponseEntity<PageResponse<GameResponse>> getGames(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        var pageable = PageRequest.of(page - 1, size);
        return ResponseEntity.ok(PageResponse.from(gameService.getByPage(pageable)));
    }

    @GetMapping("/slug/{slug}")
    public GameResponse getBySlug(@PathVariable String slug) {
        return gameService.getBySlug(slug);
    }

    @GetMapping("/search")
    public ResponseEntity<PageResponse<GameResponse>> search(
            @RequestParam(required = false) String game,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        var pageable = PageRequest.of(page - 1, size);
        return ResponseEntity.ok(PageResponse.from(gameService.search(game, pageable)));
    }
}
