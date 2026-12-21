package uz.miramarket.miramarket.catalog.game.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.miramarket.catalog.game.dto.GameDetailsResponse;
import uz.miramarket.miramarket.catalog.game.dto.GameRequest;
import uz.miramarket.miramarket.catalog.game.dto.GameResponse;
import uz.miramarket.miramarket.catalog.game.entity.Game;
import uz.miramarket.miramarket.catalog.game.repository.GameRepository;
import uz.miramarket.miramarket.common.exception.exceptions.GameNotFoundException;
import uz.miramarket.miramarket.common.exception.exceptions.SlugAlreadyTakenException;

@Service
@RequiredArgsConstructor
public class GameService {

    private final GameRepository gameRepository;
    private final GameImageService gameImageService;

    @Transactional
    public GameDetailsResponse create(GameRequest request, MultipartFile gameImage) {
        if (gameRepository.existsBySlug(request.slug())) {
            throw new SlugAlreadyTakenException("SLUG_TAKEN");
        }

        Game game = Game.builder()
                .name(request.name())
                .slug(request.slug())
                .build();
        gameImageService.replace(game, gameImage);
        return toResponseWithDetails(gameRepository.save(game));
    }

    @Transactional
    public GameDetailsResponse changeStatus(Long id, boolean active) {
        Game game = findGame(id);
        game.setActive(active);
        return toResponseWithDetails(game);
    }

    private GameResponse toResponse(Game game) {
        return new GameResponse(game.getId(), game.getName(), game.getSlug(), game.getImageUrl());
    }

    private GameDetailsResponse toResponseWithDetails(Game game) {
        return new GameDetailsResponse(game.getId(), game.getName(), game.getSlug(), game.getImageUrl(), game.isActive());
    }

    public GameDetailsResponse getById(Long id) {
        return toResponseWithDetails(findGame(id));
    }

    private Game findGame(Long id) {
        return gameRepository.findById(id)
                .orElseThrow(() -> new GameNotFoundException("GAME_NOT_FOUND"));
    }

    public GameResponse getBySlug(String slug) {
        return gameRepository.findBySlugAndActiveTrue(slug)
                .map(this::toResponse)
                .orElseThrow(() -> new GameNotFoundException("GAME_NOT_FOUND"));
    }

    public Page<GameResponse> getByPage(Pageable pageable) {
        return gameRepository.findByActiveTrueOrderByNameAscIdAsc(pageable).map(this::toResponse);
    }

    public Page<GameResponse> search(String game, Pageable pageable) {
        if (game == null || game.isBlank()) {
            return getByPage(pageable);
        }
        return gameRepository.searchGames(pageable, game.strip()).map(this::toResponse);
    }
}
