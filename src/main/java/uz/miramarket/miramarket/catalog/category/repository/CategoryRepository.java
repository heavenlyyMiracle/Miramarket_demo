package uz.miramarket.miramarket.catalog.category.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.miramarket.miramarket.catalog.category.entity.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByGameIdAndSlug(Long gameId, String slug);

    Optional<Category> findByGame_SlugAndSlugAndGame_ActiveTrueAndActiveTrue(String gameSlug, String slug);


    List<Category> findByGameSlugAndGameActiveTrueAndActiveTrueOrderBySortOrder(String gameSlug);

}