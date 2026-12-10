package com.kritsanas.shopping.product.api;

import com.kritsanas.shopping.product.dto.response.ImageResponse;
import com.kritsanas.shopping.model.image.Image;
import com.kritsanas.shopping.product.service.ImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/v1/images")
@RequiredArgsConstructor
public class ImageController {

    private final ImageService imageService;

    @GetMapping
    public List<ImageResponse> readAll() {
        return imageService.readAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> readOne(@PathVariable Long id) {
        Image image = imageService.readOne(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .body(image.getData());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ImageResponse upload(@RequestParam("file") MultipartFile file) throws IOException {
        return imageService.upload(file);
    }
}
