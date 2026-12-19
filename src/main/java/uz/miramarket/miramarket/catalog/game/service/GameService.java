package uz.miramarket.miramarket.catalog.game.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uz.miramarket.miramarket.catalog.game.dto.GameRequest;
import uz.miramarket.miramarket.catalog.game.dto.GameResponse;
import uz.miramarket.miramarket.catalog.game.entity.Game;
import uz.miramarket.miramarket.catalog.game.repository.GameRepository;
import uz.miramarket.miramarket.common.exception.exceptions.SlugAlreadyTakenException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GameService {

    private final GameRepository gameRepository;

    public List<GameResponse> getAll() {
        return gameRepository.findByActiveTrueOrderByName().stream()
                .map(this::toResponse)
                .toList();
    }

    public GameResponse create(GameRequest request) {
        if (gameRepository.existsBySlug(request.slug())) {
            throw new SlugAlreadyTakenException("SLUG_TAKEN");
        }
        Game game = Game.builder()
                .name(request.name())
                .slug(request.slug())
                .build();
        return toResponse(gameRepository.save(game));
    }

    private GameResponse toResponse(Game game) {
        return new GameResponse(game.getId(), game.getName(), game.getSlug());
    }
}
