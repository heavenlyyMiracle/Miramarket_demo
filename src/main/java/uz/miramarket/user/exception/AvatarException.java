package uz.miramarket.user.exception;

import java.io.IOException;

public class AvatarException extends RuntimeException {
    public AvatarException(String message) {
        super(message);
    }
    public AvatarException(String message, IOException e) {
        super(message, e);
    }
}
