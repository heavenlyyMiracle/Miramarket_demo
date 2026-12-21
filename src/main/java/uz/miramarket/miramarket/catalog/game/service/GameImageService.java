package uz.miramarket.miramarket.catalog.game.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.miramarket.common.image.ImageStorage;
import uz.miramarket.miramarket.catalog.game.entity.Game;

import java.util.UUID;

@Service
public class GameImageService {
    public static final String IMAGE_PATH = "/api/games/images/";
    private final ImageStorage storage;

    public GameImageService(@Value("${game.image.upload:uploads/games}") String path) {
        storage = new ImageStorage(path, IMAGE_PATH);
    }

    public Resource getImage(UUID id) {
        return storage.getImage(id);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void replace(Game game, MultipartFile file) {
        game.setImageUrl(storage.replace(game.getImageUrl(), file));
    }
}
