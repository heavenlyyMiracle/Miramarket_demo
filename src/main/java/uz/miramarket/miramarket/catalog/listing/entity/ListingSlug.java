package uz.miramarket.miramarket.catalog.listing.entity;

import java.util.Locale;

final class ListingSlug {
    static final int MAX_LENGTH = 70;
    private static final String LETTERS = "абвгдеёжзийклмнопрстуфхцчшщъыьэюяіїєґўқғҳ";
    private static final String[] LATIN = {
            "a","b","v","g","d","e","yo","zh","z","i","y","k","l","m","n","o",
            "p","r","s","t","u","f","kh","ts","ch","sh","shch","","y","","e","yu","ya",
            "i","yi","ye","g","o","q","g","h"
    };

    private ListingSlug() {}

    static String fromTitle(String title) {
        StringBuilder text = new StringBuilder();
        for (char letter : title.toLowerCase(Locale.ROOT).toCharArray()) {
            int index = LETTERS.indexOf(letter);
            if (index >= 0) text.append(LATIN[index]);
            else if (letter != '\'' && letter != '’' && letter != 'ʻ') text.append(letter);
        }
        String slug = text.toString().replaceAll("[^a-z0-9]+", "-").replaceFirst("^-", "");
        slug = slug.substring(0, Math.min(slug.length(), MAX_LENGTH)).replaceFirst("-$", "");
        return slug.isEmpty() ? "listing" : slug;
    }
}
