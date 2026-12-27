package com.sceneflow.service.impl;

import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Set;

final class PosterImage {
    static byte[] read(MultipartFile file) {
        String error = "Geçerli bir JPG veya PNG seçin (en fazla 5 MB ve 16 megapiksel).";
        if (file.getSize() > 5242880) throw new IllegalArgumentException(error);
        try (var input = file.getInputStream();
             var stream = ImageIO.createImageInputStream(input)) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IllegalArgumentException(error);
            var reader = readers.next();
            try {
                if (!Set.of("JPEG", "PNG").contains(reader.getFormatName().toUpperCase(java.util.Locale.ROOT)))
                    throw new IllegalArgumentException(error);
                reader.setInput(stream);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if ((long) w * h > 16000000 || Math.max(w,h) > 8192)
                    throw new IllegalArgumentException(error);
                double scale = Math.min(1, 1600.0 / Math.max(w,h));
                var image = new BufferedImage(Math.max(1,(int)(w*scale)), Math.max(1,(int)(h*scale)),
                        BufferedImage.TYPE_INT_RGB);
                var graphics = image.createGraphics();
                try {
                    graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                            java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    graphics.drawImage(reader.read(0), 0, 0, image.getWidth(), image.getHeight(), null);
                } finally {
                    graphics.dispose();
                }
                var output = new ByteArrayOutputStream();
                ImageIO.write(image, "jpg", output);
                return output.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new IllegalArgumentException(error, e);
        }
    }
}