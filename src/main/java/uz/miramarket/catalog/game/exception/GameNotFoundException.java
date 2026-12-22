package uz.miramarket.catalog.game.exception;

import uz.miramarket.common.exception.ItemNotFoundException;

public class GameNotFoundException extends ItemNotFoundException {
    public GameNotFoundException(String message) {
        super(message);
    }
}
