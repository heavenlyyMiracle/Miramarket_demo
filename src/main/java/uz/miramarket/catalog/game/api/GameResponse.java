package uz.miramarket.catalog.game.api;

public record GameResponse(
        Long id, String name,
        String slug, String imageUrl) {

}
