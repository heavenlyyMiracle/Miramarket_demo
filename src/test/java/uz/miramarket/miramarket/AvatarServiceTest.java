package uz.miramarket.miramarket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import uz.miramarket.miramarket.common.exception.exceptions.AvatarException;
import uz.miramarket.miramarket.common.exception.exceptions.InvalidAvatarException;
import uz.miramarket.miramarket.user.entity.User;
import uz.miramarket.miramarket.user.service.AvatarService;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.transaction.support.TransactionSynchronization.*;

class AvatarServiceTest {
    @TempDir Path dir;

    private MockMultipartFile image(int width) throws IOException {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, 2, BufferedImage.TYPE_INT_RGB), "png", bytes);
        return new MockMultipartFile("file", bytes.toByteArray());
    }

    private void replace(User user, MockMultipartFile file, int outcome) {
        TransactionSynchronizationManager.initSynchronization();
        try {
            new AvatarService(dir.toString()).replace(user, file);
        } finally {
            try {
                for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                    sync.afterCompletion(outcome);
                }
            } finally {
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }

    @Test
    void failedReplacementPreservesOriginal() throws IOException {
        var user = new User();
        replace(user, image(3), STATUS_COMMITTED);
        var original = dir.resolve(user.getAvatar() + ".png");
        for (var invalid : new MockMultipartFile[]{new MockMultipartFile("file", new byte[0]),
                new MockMultipartFile("file", new byte[]{1, 2}), image(4097)}) {
            assertThrows(InvalidAvatarException.class, () -> replace(user, invalid, STATUS_ROLLED_BACK));
        }
        replace(user, image(4), STATUS_ROLLED_BACK);
        assertTrue(Files.exists(original));
        assertFalse(Files.exists(dir.resolve(user.getAvatar() + ".png")));
    }

    @Test
    void committedReplacementAndRemovalCleanUpFiles() throws IOException {
        var user = new User();
        replace(user, image(3), STATUS_COMMITTED);
        var original = dir.resolve(user.getAvatar() + ".png");
        replace(user, image(4), STATUS_COMMITTED);
        assertFalse(Files.exists(original));
        var resource = new AvatarService(dir.toString()).getAvatar(UUID.fromString(user.getAvatar()));
        assertEquals(4, ImageIO.read(resource.getFile()).getWidth());
        replace(user, null, STATUS_COMMITTED);
        assertNull(user.getAvatar());
        assertFalse(resource.exists());
    }

    @Test
    void failedWriteRaisesStorageError() throws IOException {
        dir = Files.createFile(dir.resolve("file"));
        assertThrows(AvatarException.class, () -> replace(new User(), image(3), STATUS_ROLLED_BACK));
    }
}
