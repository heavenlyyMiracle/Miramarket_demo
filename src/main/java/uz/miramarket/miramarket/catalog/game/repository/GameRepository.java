package uz.miramarket.miramarket.catalog.game.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.miramarket.miramarket.catalog.game.entity.Game;

import java.util.Optional;

public interface GameRepository extends JpaRepository<Game, Long> {

    Optional<Game> findBySlugAndActiveTrue(String slug);

    boolean existsBySlug(String slug);

    Page<Game> findByActiveTrueOrderByNameAscIdAsc(Pageable pageable);

    @Query("""
            select g from Game g
            where g.active = true
              and locate(lower(:game), lower(g.name)) > 0
            order by g.name asc, g.id asc
            """)
    Page<Game> searchGames(Pageable pageable, @Param("game") String game);
}
