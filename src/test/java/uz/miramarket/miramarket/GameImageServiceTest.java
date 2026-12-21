package uz.miramarket.miramarket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.miramarket.catalog.game.entity.Game;
import uz.miramarket.miramarket.catalog.game.service.GameImageService;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.transaction.support.TransactionSynchronization.*;

class GameImageServiceTest {
    @TempDir Path dir;

    private UUID imageId(Game game) {
        assertTrue(game.getImageUrl().startsWith("/api/games/images/"));
        return UUID.fromString(game.getImageUrl().substring(GameImageService.IMAGE_PATH.length()));
    }

    private MockMultipartFile image(int width) throws IOException {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, 2, BufferedImage.TYPE_INT_RGB), "png", bytes);
        return new MockMultipartFile("file", bytes.toByteArray());
    }

    private void replace(Game game, MockMultipartFile file, int outcome) {
        TransactionSynchronizationManager.initSynchronization();
        try {
            new GameImageService(dir.toString()).replace(game, file);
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
        var game = new Game();
        replace(game, image(3), STATUS_COMMITTED);
        var original = dir.resolve(imageId(game) + ".png");
        for (var invalid : new MockMultipartFile[]{new MockMultipartFile("file", new byte[0]),
                new MockMultipartFile("file", new byte[]{1, 2}), image(4097)}) {
            var error = assertThrows(ResponseStatusException.class, () -> replace(game, invalid, STATUS_ROLLED_BACK));
            assertEquals(400, error.getStatusCode().value());
        }
        replace(game, image(4), STATUS_ROLLED_BACK);
        assertTrue(Files.exists(original));
        assertFalse(Files.exists(dir.resolve(imageId(game) + ".png")));
    }

    @Test
    void committedReplacementAndRemovalCleanUpFiles() throws IOException {
        var game = new Game();
        replace(game, image(3), STATUS_COMMITTED);
        var original = dir.resolve(imageId(game) + ".png");
        replace(game, image(4), STATUS_COMMITTED);
        assertFalse(Files.exists(original));
        var resource = new GameImageService(dir.toString()).getImage(imageId(game));
        assertEquals(4, ImageIO.read(resource.getFile()).getWidth());
        replace(game, null, STATUS_COMMITTED);
        assertNull(game.getImageUrl());
        assertFalse(resource.exists());
    }

    @Test
    void missingImageReturnsNotFound() {
        var service = new GameImageService(dir.toString());
        var error = assertThrows(ResponseStatusException.class, () -> service.getImage(UUID.randomUUID()));
        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void failedWriteRaisesStorageError() throws IOException {
        dir = Files.createFile(dir.resolve("file"));
        var error = assertThrows(ResponseStatusException.class, () -> replace(new Game(), image(3), STATUS_ROLLED_BACK));
        assertEquals(500, error.getStatusCode().value());
    }
}
