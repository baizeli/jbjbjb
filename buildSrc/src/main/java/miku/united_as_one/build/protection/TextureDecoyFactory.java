package miku.united_as_one.build.protection;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Objects;
import java.util.SplittableRandom;

/** Creates ordinary previewable PNG covers solely from the audited mother images. */
public final class TextureDecoyFactory {
    private static final int[] SIZES = {64, 96, 128, 192, 256};
    private TextureDecoyFactory() {}

    public static byte[] create(String logicalPath, byte[] buildId, List<BufferedImage> mothers) throws IOException {
        Objects.requireNonNull(logicalPath, "logicalPath");
        if (buildId == null || buildId.length != 16) throw new IllegalArgumentException("16-byte build ID required");
        if (mothers == null || mothers.size() < 2 || mothers.stream().anyMatch(Objects::isNull))
            throw new IOException("two decoy mother images are required");
        SplittableRandom random = new SplittableRandom(seed(buildId, logicalPath));
        BufferedImage mother = mothers.get(random.nextInt(mothers.size()));
        int width = SIZES[random.nextInt(SIZES.length)];
        int height = SIZES[random.nextInt(SIZES.length)];
        double targetRatio = (double) width / height;
        int cropWidth = mother.getWidth(), cropHeight = mother.getHeight();
        if ((double) cropWidth / cropHeight > targetRatio) cropWidth = Math.max(1, (int) (cropHeight * targetRatio));
        else cropHeight = Math.max(1, (int) (cropWidth / targetRatio));
        int cropX = random.nextInt(mother.getWidth() - cropWidth + 1);
        int cropY = random.nextInt(mother.getHeight() - cropHeight + 1);
        boolean mirror = random.nextBoolean();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            AffineTransform transform = new AffineTransform();
            if (mirror) { transform.translate(width, 0); transform.scale(-1, 1); }
            transform.scale((double) width / cropWidth, (double) height / cropHeight);
            transform.translate(-cropX, -cropY);
            graphics.drawImage(mother, transform, null);
        } finally { graphics.dispose(); }
        int redShift = random.nextInt(-18, 19), greenShift = random.nextInt(-18, 19), blueShift = random.nextInt(-18, 19);
        boolean alphaMask = random.nextInt(4) == 0;
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            int pixel = result.getRGB(x, y);
            int noise = random.nextInt(-5, 6);
            int red = clamp(((pixel >>> 16) & 255) + redShift + noise);
            int green = clamp(((pixel >>> 8) & 255) + greenShift + noise);
            int blue = clamp((pixel & 255) + blueShift + noise);
            int alpha = alphaMask ? 224 + random.nextInt(32) : 255;
            result.setRGB(x, y, (alpha << 24) | (red << 16) | (green << 8) | blue);
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(result, "PNG", bytes)) throw new IOException("PNG writer is unavailable");
        return bytes.toByteArray();
    }

    private static long seed(byte[] buildId, String path) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(buildId); digest.update(path.getBytes(StandardCharsets.UTF_8));
            byte[] value = digest.digest();
            long seed = 0;
            for (int i = 0; i < 8; i++) seed = (seed << 8) | (value[i] & 255L);
            return seed;
        } catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    private static int clamp(int value) { return Math.max(0, Math.min(255, value)); }
}
