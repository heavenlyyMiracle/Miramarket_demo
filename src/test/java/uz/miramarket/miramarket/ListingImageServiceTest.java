package uz.miramarket.miramarket;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.miramarket.catalog.listing.service.ListingImageService;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ListingImageServiceTest {
    @TempDir Path dir;
    private ListingImageService service;

    @BeforeEach
    void start() {
        service = new ListingImageService(dir.toString());
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void clear() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    private MockMultipartFile image(int width) throws IOException {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, 2, BufferedImage.TYPE_INT_RGB), "jpeg", bytes);
        return new MockMultipartFile("images", bytes.toByteArray());
    }

    @Test
    void returnsImagesInUploadOrder() throws IOException {
        assertTrue(service.saveAll(null).isEmpty());
        var urls = service.saveAll(List.of(image(3), image(4)));
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_COMMITTED));
        assertEquals(2, urls.size());
        for (int i = 0; i < urls.size(); i++) {
            assertTrue(urls.get(i).startsWith("/api/listings/images/"));
            var id = UUID.fromString(urls.get(i).substring(ListingImageService.IMAGE_PATH.length()));
            assertEquals(i + 3, ImageIO.read(service.getImage(id).getFile()).getWidth());
        }
    }

    @Test
    void rollbackCleansEarlierFilesWhenLaterImageIsInvalid() throws IOException {
        var files = List.of(image(3), new MockMultipartFile("images", new byte[]{1}));
        var error = assertThrows(ResponseStatusException.class, () -> service.saveAll(files));
        assertEquals(400, error.getStatusCode().value());
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
        try (var paths = Files.list(dir)) {
            assertEquals(0, paths.count());
        }
    }
}
