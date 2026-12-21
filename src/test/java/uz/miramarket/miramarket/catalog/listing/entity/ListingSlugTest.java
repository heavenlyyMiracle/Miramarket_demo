package uz.miramarket.miramarket.catalog.listing.entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ListingSlugTest {
    @Test
    void latinSlugSurvivesRename() {
        var listing = Listing.builder().title("Продам аккаунт — Dota 2!").build();
        listing.initializeSlug();
        listing.setTitle("Обновлённое название");
        assertEquals("prodam-akkaunt-dota-2", listing.getSlug());
    }

    @Test
    void keepsLegacyLinkOnFirstEdit() {
        var listing = Listing.builder().id(10L).title("Ёж и щука").build();
        assertEquals("yozh-i-shchuka", listing.getSlug());
        listing.setTitle("Новое название");
        assertEquals("yozh-i-shchuka", listing.getSlug());
    }

    @Test
    void handlesNonLatinTitlesAndLimitsLength() {
        assertEquals("listing", ListingSlug.fromTitle("✨✨✨"));
        assertEquals("oyin-gisht", ListingSlug.fromTitle("O'yin Ғишт"));
        assertTrue(ListingSlug.fromTitle("Щ!".repeat(70)).matches("[a-z-]{1,69}[a-z]"));
    }
}
