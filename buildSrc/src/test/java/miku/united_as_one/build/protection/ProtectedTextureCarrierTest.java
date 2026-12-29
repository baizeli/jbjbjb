package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProtectedTextureCarrierTest {
    @Test void decoyIsPreviewableAndDoesNotUseSourceTexturePixels() throws Exception {
        Path root = Path.of(System.getProperty("protection.projectRoot"));
        List<BufferedImage> mothers = List.of(
                ImageIO.read(root.resolve("gradle/protection/decoys/7.jpg").toFile()),
                ImageIO.read(root.resolve("gradle/protection/decoys/8.jpg").toFile()));
        byte[] buildId = new byte[16];
        Arrays.fill(buildId, (byte) 0x53);
        BufferedImage source = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        source.setRGB(0, 0, 0xffff00ff);

        byte[] carrier = TextureDecoyFactory.create(
                "assets/genius_genesis/textures/item/test.png", buildId, mothers);
        BufferedImage preview = ImageIO.read(new ByteArrayInputStream(carrier));

        assertNotNull(preview);
        assertNotEquals(16, preview.getWidth());
        assertNotEquals(16, preview.getHeight());
        assertTrue(List.of(64, 96, 128, 192, 256).contains(preview.getWidth()));
        assertTrue(List.of(64, 96, 128, 192, 256).contains(preview.getHeight()));
        assertFalse(samePixels(source, preview));
        assertArrayEquals(carrier, TextureDecoyFactory.create(
                "assets/genius_genesis/textures/item/test.png", buildId, mothers));
    }

    @Test void encryptedTextureRecordRoundTripsInsideNormalPng() throws Exception {
        byte[] key = new byte[32];
        byte[] nonce = new byte[12];
        Arrays.fill(key, (byte) 7);
        Arrays.fill(nonce, (byte) 9);
        String path = "assets/genius_genesis/textures/item/test.png";
        byte[] original = {1, 2, 3, 4, 5};
        byte[] encrypted = BuildTextureRecordFormat.encrypt(path, original, key, nonce);
        byte[] cover = ProtectedPngShardWriter.png(new byte[]{8, 7, 6});
        byte[] carrier = ProtectedPngChunks.replace(cover,
                Map.of(ProtectedPngChunks.TEXTURE_DATA, encrypted));

        assertNotNull(ImageIO.read(new ByteArrayInputStream(carrier)));
        byte[] record = ProtectedPngChunks.read(carrier).get(ProtectedPngChunks.TEXTURE_DATA);
        assertArrayEquals(original, BuildTextureRecordFormat.decrypt(record, path, key));
    }

    private static boolean samePixels(BufferedImage left, BufferedImage right) {
        if (left.getWidth() != right.getWidth() || left.getHeight() != right.getHeight()) return false;
        for (int y = 0; y < left.getHeight(); y++)
            for (int x = 0; x < left.getWidth(); x++)
                if (left.getRGB(x, y) != right.getRGB(x, y)) return false;
        return true;
    }
}
