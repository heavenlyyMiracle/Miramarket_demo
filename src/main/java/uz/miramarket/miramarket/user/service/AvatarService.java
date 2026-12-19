package uz.miramarket.miramarket.user.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.miramarket.common.exception.exceptions.AvatarException;
import uz.miramarket.miramarket.common.exception.exceptions.AvatarNotFoundException;
import uz.miramarket.miramarket.common.exception.exceptions.InvalidAvatarException;
import uz.miramarket.miramarket.user.entity.User;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Slf4j
@Service
public class AvatarService {
    private static final int MAX_SIDE = 4096;
    private final Path uploadDir;

    public AvatarService(@Value("${profile.avatar.upload:uploads/images}") String path) {
        this.uploadDir = Path.of(path);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    @CacheEvict(cacheNames = "cacheAvatar", key = "#user.avatar")
    public void replace(User user, MultipartFile file) {
        String previous = user.getAvatar();
        String next = file == null ? null : UUID.randomUUID().toString();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) delete(previous);
                if (status == STATUS_ROLLED_BACK) delete(next);
            }
        });

        if (file != null) {
            BufferedImage image = decode(file);
            try {
                Files.createDirectories(uploadDir);
                try (var output = Files.newOutputStream(path(next))) {
                    if (!ImageIO.write(image, "png", output)) {
                        throw new AvatarException("PNG encoder unavailable");
                    }
                }
            } catch (IOException e) {
                throw new AvatarException("Failed to save avatar", e);
            }
        }
        user.setAvatar(next);
    }

    private BufferedImage decode(MultipartFile file) {
        if (file.isEmpty()) throw new InvalidAvatarException("Empty image");
        try (var stream = file.getInputStream();
             var input = new MemoryCacheImageInputStream(stream)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new InvalidAvatarException("Invalid image");
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (reader.getWidth(0) > MAX_SIDE || reader.getHeight(0) > MAX_SIDE) {
                    throw new InvalidAvatarException("Image exceeds 4096 pixels per side");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new InvalidAvatarException("Invalid image");
        }
    }

    private Path path(String id) {
        return uploadDir.resolve(id + ".png");
    }

    @Cacheable(cacheNames = "cacheAvatar", key = "#id")
    public Resource getAvatar(UUID id) {
        Resource resource = new FileSystemResource(path(id.toString()));
        if (!resource.isReadable()) throw new AvatarNotFoundException("Avatar not found");
        return resource;
    }

    private void delete(String id) {
        if (id == null) return;
        try {
            Files.deleteIfExists(path(UUID.fromString(id).toString()));
        } catch (IOException | IllegalArgumentException e) {
            log.warn("Failed to remove unused avatar {}", id, e);
        }
    }
}
