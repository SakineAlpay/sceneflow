package com.sceneflow.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import static org.junit.jupiter.api.Assertions.*;

class PosterImageTest {
    @Test void acceptsAndResizes() throws Exception {
        for(String type : new String[]{"png","jpg"}) {
            var out = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(2000,1000,BufferedImage.TYPE_INT_RGB),type,out);
            var data = PosterImage.read(new MockMultipartFile("poster",out.toByteArray()));
            assertEquals(1600,ImageIO.read(new ByteArrayInputStream(data)).getWidth());
            assertEquals(255,data[0]&255);
        }
    }
    @Test void rejectsFakeImage() {
        assertThrows(IllegalArgumentException.class, () -> PosterImage.read(
                new MockMultipartFile("poster","fake.jpg","image/jpeg",new byte[]{1,2})));
    }
    @Test void rejectsOversize() {
        assertThrows(IllegalArgumentException.class, () -> PosterImage.read(
                new MockMultipartFile("poster",new byte[5242881])));
    }
}