package uz.miramarket.miramarket.catalog.listing.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.miramarket.common.image.ImageStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ListingImageService {
    public static final String IMAGE_PATH = "/api/listings/images/";
    private final ImageStorage storage;

    public ListingImageService(@Value("${listing.image.upload:uploads/listings}") String path) {
        storage = new ImageStorage(path, IMAGE_PATH);
    }

    public Resource getImage(UUID id) {
        return storage.getImage(id);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<String> saveAll(List<? extends MultipartFile> files) {
        List<String> urls = new ArrayList<>();
        if (files != null) {
            for (MultipartFile file : files) {
                urls.add(storage.replace(null, file));
            }
        }
        return urls;
    }
}
