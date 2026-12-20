package uz.miramarket.miramarket.catalog.game.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.miramarket.catalog.game.entity.Game;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Slf4j
@Service
public class GameImageService {
    public static final String IMAGE_PATH = "/api/games/images/";
    private static final int MAX_SIDE = 4096;
    private final Path uploadDir;

    public GameImageService(@Value("${game.image.upload}") String path) {
        this.uploadDir = Path.of(path);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void replace(Game game, MultipartFile file) {
        String previous = game.getImageUrl();
        String next = file == null ? null : UUID.randomUUID().toString();
        if (file != null) {
            BufferedImage image = decode(file);
            try {
                Files.createDirectories(uploadDir);
                try (var output = Files.newOutputStream(path(next), java.nio.file.StandardOpenOption.CREATE_NEW)) {
                    registerCleanup(previous, next);
                    if (!ImageIO.write(image, "png", output)) {
                        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "PNG encoder unavailable");
                    }
                }
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save game image", e);
            }
        } else {
            registerCleanup(previous, null);
        }
        game.setImageUrl(next == null ? null : IMAGE_PATH + next);
    }

    private void registerCleanup(String previous, String next) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) deletePrevious(previous);
                if (status == STATUS_ROLLED_BACK) delete(next);
            }
        });
    }

    private BufferedImage decode(MultipartFile file) {
        if (file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty image");
        try (var stream = file.getInputStream();
             var input = new MemoryCacheImageInputStream(stream)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image");
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (reader.getWidth(0) > MAX_SIDE || reader.getHeight(0) > MAX_SIDE) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image exceeds 4096 pixels per side");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image");
        }
    }

    private Path path(String id) {
        return uploadDir.resolve(id + ".png");
    }

    public Resource getImage(UUID id) {
        Resource resource = new FileSystemResource(path(id.toString()));
        if (!resource.isReadable()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Game image not found");
        return resource;
    }

    private void deletePrevious(String url) {
        if (url != null && url.startsWith(IMAGE_PATH)) {
            delete(url.substring(IMAGE_PATH.length()));
        }
    }

    private void delete(String id) {
        if (id == null) return;
        try {
            Files.deleteIfExists(path(UUID.fromString(id).toString()));
        } catch (IOException | IllegalArgumentException e) {
            log.warn("Failed to remove unused game image {}", id, e);
        }
    }
}
