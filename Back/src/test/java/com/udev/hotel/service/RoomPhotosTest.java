package com.udev.hotel.service;

import java.util.List;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import static org.assertj.core.api.Assertions.*;

class RoomPhotosTest {
    @Test
    void rejectsNonImageDespiteMimeLabel() {
        var file = new MockMultipartFile("photo", "sample.jpg", "image/jpeg", new byte[]{1, 2});
        assertThatThrownBy(() -> RoomPhotos.decode(List.of(file))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void limitsLargeUploadsWithoutStretching() throws Exception {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3840, 2160, BufferedImage.TYPE_INT_RGB), "jpeg", bytes);
        var file = new MockMultipartFile("photo", bytes.toByteArray());
        var photo = RoomPhotos.decode(List.of(file)).getFirst();
        var decoded = ImageIO.read(new java.io.ByteArrayInputStream(photo));
        assertThat(decoded.getWidth()).isEqualTo(960);
        assertThat(decoded.getHeight()).isEqualTo(540);
    }

    @Test
    void reencodesOnlyTheImage() throws Exception {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB), "png", bytes);
        int length = bytes.size();
        bytes.write(99);
        var file = new MockMultipartFile("photo", bytes.toByteArray());
        assertThat(RoomPhotos.decode(List.of(file)).getFirst()).hasSize(length);
    }
}
