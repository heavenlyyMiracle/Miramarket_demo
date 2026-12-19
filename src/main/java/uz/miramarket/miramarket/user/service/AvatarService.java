package uz.miramarket.miramarket.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.miramarket.common.exception.exceptions.AvatarException;
import uz.miramarket.miramarket.user.entity.User;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class AvatarService {

    private final Path uploadDir;

    public AvatarService(@Value("${profile.avatar.upload}") String path) {
        this.uploadDir = Path.of(path);
    }

    public String upload(MultipartFile avatar) {
        try {
            Files.createDirectories(uploadDir);

            String id = UUID.randomUUID().toString();

            Path path = uploadDir.resolve(id + ".png");

            try (InputStream input = avatar.getInputStream()) {

                BufferedImage image = ImageIO.read(input);

                if (image == null) {
                    throw new AvatarException("Invalid image");
                }

                ImageIO.write(image, "png", path.toFile());
            }

            return id;

        } catch (IOException e) {
            return null;
        }
    }


    public void deleteExistingAvatar(User user) {

        if (user.getAvatar() == null) {
            return;
        }

        try {
            Files.deleteIfExists(uploadDir.resolve(user.getAvatar()));
            user.setAvatar(null);
        } catch (IOException e) {
            throw new AvatarException("Could not delete avatar file");
        }


    }



}

