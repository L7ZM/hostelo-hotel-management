package com.udev.hotel.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import org.springframework.web.multipart.MultipartFile;

final class RoomPhotos {
    private RoomPhotos() {}

    static List<byte[]> decode(List<MultipartFile> uploads) {
        if (uploads == null || uploads.isEmpty() || uploads.size() > 6)
            throw new IllegalArgumentException("Supply one to six photos");
        return uploads.stream().map(RoomPhotos::normalize).collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
    }

    private static byte[] normalize(MultipartFile upload) {
        try (var stream = upload.getInputStream(); var image = ImageIO.createImageInputStream(stream)) {
            var readers = ImageIO.getImageReaders(image);
            if (!readers.hasNext()) throw new IllegalArgumentException("Invalid image");
            var reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!format.equalsIgnoreCase("jpeg") && !format.equalsIgnoreCase("png"))
                    throw new IllegalArgumentException("Unsupported image");
                reader.setInput(image);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 12_000_000)
                    throw new IllegalArgumentException("Image too large");
                var output = new ByteArrayOutputStream();
                var source = reader.read(0);
                int longest = Math.max(source.getWidth(), source.getHeight());
                if (longest > 960) {
                    double scale = 960.0 / longest;
                    var resized = new java.awt.image.BufferedImage(
                            Math.max(1, (int) Math.round(source.getWidth() * scale)),
                            Math.max(1, (int) Math.round(source.getHeight() * scale)),
                            java.awt.image.BufferedImage.TYPE_INT_RGB);
                    var graphics = resized.createGraphics();
                    try {
                        graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                                java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                        graphics.drawImage(source, 0, 0, resized.getWidth(), resized.getHeight(),
                                java.awt.Color.WHITE, null);
                    } finally {
                        graphics.dispose();
                    }
                    source = resized;
                    format = "jpeg";
                }
                ImageIO.write(source, format, output);
                if (output.size() > 5 * 1024 * 1024) throw new IllegalArgumentException("Image too large");
                return output.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException invalid) {
            throw new IllegalArgumentException("Unreadable image", invalid);
        }
    }
}
