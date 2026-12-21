package uz.miramarket.miramarket.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.miramarket.common.exception.exceptions.AvatarException;
import uz.miramarket.miramarket.common.exception.exceptions.AvatarNotFoundException;
import uz.miramarket.miramarket.common.exception.exceptions.InvalidAvatarException;
import uz.miramarket.miramarket.user.entity.User;
import uz.miramarket.miramarket.common.image.ImageStorage;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.UUID;

@Service
public class AvatarService {
    private final ImageStorage storage;

    public AvatarService(@Value("${profile.avatar.upload:uploads/images}") String path) {
        storage = new ImageStorage(path, "");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void replace(User user, MultipartFile file) {
        try {
            user.setAvatar(storage.replace(user.getAvatar(), file));
        } catch (ResponseStatusException e) {
            if (e.getStatusCode().value() == 400) throw new InvalidAvatarException(e.getReason());
            if (e.getCause() instanceof IOException cause) throw new AvatarException("Failed to save avatar", cause);
            throw new AvatarException(e.getReason());
        }
    }

    public Resource getAvatar(UUID id) {
        try {
            return storage.getImage(id);
        } catch (ResponseStatusException e) {
            if (e.getStatusCode().value() == 404) throw new AvatarNotFoundException("Avatar not found");
            throw e;
        }
    }
}
