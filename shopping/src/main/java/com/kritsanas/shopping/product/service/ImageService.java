package com.kritsanas.shopping.product.service;

import com.kritsanas.shopping.product.dto.response.ImageResponse;
import com.kritsanas.shopping.product.jpa.ImageRepository;
import com.kritsanas.shopping.model.image.Image;
import lombok.RequiredArgsConstructor;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ImageService {

    private static final int MAX_WIDTH = 1920;
    private static final int MAX_HEIGHT = 1080;

    private final ImageRepository imageRepository;

    public List<ImageResponse> readAll() {
        return imageRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public Image readOne(Long id) {
        return imageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Image not found: " + id));
    }

    public ImageResponse upload(MultipartFile file) throws IOException {
        byte[] resized = resize(file);

        BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(resized));
        int width = buffered.getWidth();
        int height = buffered.getHeight();

        String contentType = file.getContentType() != null ? file.getContentType() : "image/jpeg";
        Image image = Image.builder()
                .filename(file.getOriginalFilename())
                .contentType(contentType)
                .data(resized)
                .width(width)
                .height(height)
                .build();

        Image saved = imageRepository.save(image);
        return toResponse(saved);
    }

    private byte[] resize(MultipartFile file) throws IOException {
        BufferedImage original = ImageIO.read(file.getInputStream());
        if (original == null) {
            return file.getBytes();
        }

        int w = original.getWidth();
        int h = original.getHeight();

        if (w <= MAX_WIDTH && h <= MAX_HEIGHT) {
            return file.getBytes();
        }

        double ratio = Math.min((double) MAX_WIDTH / w, (double) MAX_HEIGHT / h);
        int newW = (int) (w * ratio);
        int newH = (int) (h * ratio);

        String format = resolveFormat(file.getContentType());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Thumbnails.of(original)
                .size(newW, newH)
                .outputFormat(format)
                .toOutputStream(out);
        return out.toByteArray();
    }

    private String resolveFormat(String contentType) {
        if (contentType == null) return "jpg";
        return switch (contentType) {
            case "image/png" -> "png";
            case "image/gif" -> "gif";
            case "image/webp" -> "webp";
            default -> "jpg";
        };
    }

    private ImageResponse toResponse(Image image) {
        return ImageResponse.builder()
                .id(image.getId())
                .filename(image.getFilename())
                .contentType(image.getContentType())
                .width(image.getWidth())
                .height(image.getHeight())
                .url("/v1/images/" + image.getId())
                .build();
    }
}
