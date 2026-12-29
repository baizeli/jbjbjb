package miku.united_as_one.core.protection;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;

/** Reads the bounded inert-comment payload used by protected VSH/FSH carriers. */
public final class ProtectedGlslCarrierReader {
    private static final int MAX_PAYLOAD = 2 * 1024 * 1024;
    private ProtectedGlslCarrierReader() {}

    /** Forces this bootstrap helper to link before ModLauncher starts transforming game-layer classes. */
    static void ensureLinked() {}

    public static byte[] read(InputStream input) throws IOException {
        byte[] source = input.readNBytes(MAX_PAYLOAD * 2 + 1);
        if (source.length > MAX_PAYLOAD * 2) throw new IOException("oversized GLSL carrier");
        String text = new String(source, StandardCharsets.US_ASCII);
        int start = text.lastIndexOf("/* "), end = text.indexOf(" */", Math.max(0, start));
        if (start < 0 || end < 0 || text.indexOf("/* ") != start) throw new IOException("invalid GLSL carrier comment");
        String[] lines = text.substring(start + 3, end).split("\\n", -1);
        if (lines.length < 3) throw new IOException("truncated GLSL carrier");
        String[] header = lines[0].split(" ");
        if (header.length != 3 || !header[0].matches("[A-Za-z0-9_-]{12}")
                || !lines[lines.length - 1].equals(header[0])) throw new IOException("invalid GLSL sentinel");
        int length;
        try { length = Integer.parseInt(header[1]); }
        catch (NumberFormatException e) { throw new IOException("invalid GLSL payload length", e); }
        StringBuilder encoded = new StringBuilder();
        for (int i = 1; i < lines.length - 1; i++) {
            if (lines[i].isEmpty() || lines[i].length() > 96 || (i < lines.length - 2 && lines[i].length() != 96))
                throw new IOException("invalid GLSL payload line");
            encoded.append(lines[i]);
        }
        byte[] payload;
        try { payload = Base64.getUrlDecoder().decode(encoded.toString()); }
        catch (IllegalArgumentException e) { throw new IOException("invalid GLSL payload encoding", e); }
        if (length < 1 || length > MAX_PAYLOAD || payload.length != length
                || !MessageDigest.isEqual(hash(payload), parseHash(header[2])))
            throw new IOException("GLSL carrier authentication failed");
        return payload;
    }

    private static byte[] hash(byte[] value) {
        try { return MessageDigest.getInstance("SHA-256").digest(value); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    private static byte[] parseHash(String value) throws IOException {
        if (!value.matches("[0-9a-f]{64}")) throw new IOException("invalid GLSL payload hash");
        return HexFormat.of().parseHex(value);
    }
}
