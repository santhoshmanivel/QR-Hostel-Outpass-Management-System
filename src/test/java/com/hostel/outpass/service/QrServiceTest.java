package com.hostel.outpass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hostel.outpass.util.TokenUtil;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Round trip with the real ZXing library: generate a PNG, decode it, get the same token back. */
class QrServiceTest {

    @Test
    void generatedQrDecodesToSameToken() throws Exception {
        String token = TokenUtil.newQrToken();
        byte[] png = QrService.generatePng(token, 300);
        assertTrue(png.length > 100);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(img);
        assertEquals(token, QrService.decode(img));
    }

    @Test
    void imageWithoutQrReturnsNull() {
        BufferedImage blank = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        assertNull(QrService.decode(blank));
    }
}
