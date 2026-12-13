package uz.miramarket.miramarket.user;

import lombok.Getter;

@Getter
public enum Language {
    RU("ru", "Русский"),
    UZ("uz", "O'zbekcha"),
    EN("en", "English");

    private final String code;
    private final String displayName;

    Language(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

}
