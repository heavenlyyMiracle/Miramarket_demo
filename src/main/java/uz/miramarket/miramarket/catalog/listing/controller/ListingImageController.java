package uz.miramarket.miramarket.catalog.listing.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import uz.miramarket.miramarket.catalog.listing.service.ListingImageService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ListingImageController {

    private final ListingImageService listingImageService;

    @GetMapping(value = ListingImageService.IMAGE_PATH + "{id}", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<Resource> getImage(@PathVariable UUID id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(listingImageService.getImage(id));
    }
}
