package uz.miramarket.miramarket.catalog.game.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.miramarket.miramarket.catalog.game.entity.Game;

import java.util.List;

public interface GameRepository extends JpaRepository<Game, Long> {

    boolean existsBySlug(String slug);

    List<Game> findByActiveTrueOrderByName();
}