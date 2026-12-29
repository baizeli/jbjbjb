package miku.united_as_one.build.protection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

/** Writes one bounded binary payload into a syntactically inert GLSL block comment. */
public final class ProtectedGlslCarrier {
    public enum Stage { VERTEX, FRAGMENT }
    private static final int MAX_PAYLOAD = 2 * 1024 * 1024;
    private ProtectedGlslCarrier() {}

    public static byte[] write(Stage stage, byte[] payload, SecureRandom random) throws IOException {
        if (payload == null || payload.length < 1 || payload.length > MAX_PAYLOAD)
            throw new IOException("invalid GLSL carrier payload size");
        byte[] tokenBytes = new byte[9]; random.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(payload);
        StringBuilder source = new StringBuilder(encoded.length() + 512);
        source.append("#version 150\n");
        if (stage == Stage.VERTEX) source.append("void main() { gl_Position = vec4(0.0); }\n");
        else source.append("out vec4 fragmentColor;\nvoid main() { fragmentColor = vec4(0.0); }\n");
        source.append("/* ").append(token).append(' ').append(payload.length).append(' ')
                .append(HexFormat.of().formatHex(hash(payload))).append('\n');
        for (int offset = 0; offset < encoded.length(); offset += 96)
            source.append(encoded, offset, Math.min(offset + 96, encoded.length())).append('\n');
        source.append(token).append(" */\n");
        return source.toString().getBytes(StandardCharsets.US_ASCII);
    }

    public static byte[] read(byte[] source) throws IOException {
        if (source == null || source.length > MAX_PAYLOAD * 2) throw new IOException("oversized GLSL carrier");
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
