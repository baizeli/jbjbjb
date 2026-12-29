package miku.united_as_one.build.protection;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

/** Strict metadata helpers for a one-use, manually processed VMProtect session. */
public final class ManualVmpSession {
    public static final String REQUEST = "request.properties";
    private ManualVmpSession() {}

    public static void writeRequest(Path session, Properties request) throws IOException {
        Path file = session.resolve(REQUEST);
        if (Files.exists(file)) throw new IOException("VMProtect session already exists: " + session);
        Files.createDirectories(session);
        try (OutputStream out = Files.newOutputStream(file, StandardOpenOption.CREATE_NEW)) {
            request.store(out, "One-use manual VMProtect session; do not edit");
        }
    }

    public static Properties readRequest(Path session) throws IOException {
        Path realSession = session.toAbsolutePath().normalize();
        Path file = realSession.resolve(REQUEST).normalize();
        if (!file.startsWith(realSession) || !Files.isRegularFile(file)) throw new IOException("invalid VMProtect session");
        Properties result = new Properties();
        try (InputStream in = Files.newInputStream(file)) { result.load(in); }
        String id = result.getProperty("buildId", ""), edition = result.getProperty("edition", "");
        if (!id.matches("[0-9a-f]{32}") || !Set.of("native-protected", "pure-java-protected").contains(edition)
                || !result.getProperty("base.sha256", "").matches("[0-9a-f]{64}"))
            throw new IOException("invalid VMProtect request metadata");
        return result;
    }

    static List<String> readSignedPaths(byte[] manifest, String buildId, String edition) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(manifest))) {
            if (in.readInt() != ProtectedManifestSigner.MAGIC || in.readUnsignedShort() != ContainerFormat.VERSION
                    || in.readUnsignedShort() != 0) throw new IOException("invalid signed inventory");
            if (!Arrays.equals(in.readNBytes(16), HexFormat.of().parseHex(buildId))) throw new IOException("inventory BuildId mismatch");
            int expectedEdition = edition.equals("native-protected") ? 1 : 2;
            if (in.readUnsignedByte() != expectedEdition) throw new IOException("inventory edition mismatch");
            int count = in.readInt();
            if (count < 1 || count > 10000) throw new IOException("invalid inventory entry count");
            List<String> paths = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                int length = in.readUnsignedShort();
                byte[] encoded = in.readNBytes(length);
                if (encoded.length != length) throw new EOFException("truncated inventory path");
                String path = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(encoded)).toString();
                if (path.startsWith("/") || path.contains("..") || path.contains("\\") || paths.contains(path))
                    throw new IOException("unsafe inventory path");
                in.readLong();
                if (in.readNBytes(32).length != 32) throw new EOFException("truncated inventory hash");
                paths.add(path);
            }
            if (in.read() != -1) throw new IOException("trailing inventory data");
            return List.copyOf(paths);
        } catch (IllegalArgumentException | CharacterCodingException e) {
            throw new IOException("malformed signed inventory", e);
        }
    }
}
