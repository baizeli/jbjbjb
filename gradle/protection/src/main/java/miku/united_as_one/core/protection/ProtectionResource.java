package miku.united_as_one.core.protection;

import java.io.*;
import java.net.URL;
import java.net.URLConnection;
import java.util.Map;

/** Captures the protected JAR through its fixed, previewable bootstrap PNG. */
public final class ProtectionResource {
    public static final String BOOTSTRAP_PATH = "assets/genius_genesis/textures/misc/white.png";
    private static final URL ANCHOR = ProtectionResource.class.getResource("/" + BOOTSTRAP_PATH);
    private static final Bootstrap BOOTSTRAP = readBootstrap();
    private ProtectionResource() {}

    public static boolean isProtectedArtifact() { return BOOTSTRAP.protectedArtifact(); }

    public static ProtectionBootstrapDescriptor.Descriptor descriptor() throws IOException {
        if (BOOTSTRAP.failure() != null) throw new IOException("protected bootstrap descriptor is invalid", BOOTSTRAP.failure());
        if (BOOTSTRAP.descriptor() == null) throw new IOException("protected bootstrap descriptor is missing");
        return BOOTSTRAP.descriptor();
    }

    public static InputStream open(String absolutePath) throws IOException {
        if (!absolutePath.startsWith("/") || absolutePath.contains("..") || absolutePath.contains("\\"))
            throw new IOException("invalid protection resource path");
        if (ANCHOR == null) throw new IOException("protected artifact resource anchor is missing");
        URLConnection connection = new URL(ANCHOR, "../../../../" + absolutePath.substring(1)).openConnection();
        connection.setUseCaches(false);
        return connection.getInputStream();
    }

    public static InputStream openClassIndex(String path) throws IOException { return open("/" + path); }

    private static Bootstrap readBootstrap() {
        boolean marker = packagedServiceMarker();
        if (ANCHOR == null) return new Bootstrap(marker, null,
                marker ? new IOException("protected artifact resource anchor is missing") : null);
        try (InputStream input = ANCHOR.openStream()) {
            byte[] png = input.readNBytes(128 * 1024 * 1024 + 1);
            if (png.length > 128 * 1024 * 1024) throw new IOException("oversized bootstrap PNG");
            Map<Integer, byte[]> records = ProtectedPngChunks.read(png);
            byte[] descriptor = records.get(ProtectedPngChunks.BOOTSTRAP);
            if (descriptor == null) throw new IOException("bootstrap descriptor record is missing");
            return new Bootstrap(true, ProtectionBootstrapDescriptor.decode(descriptor), null);
        } catch (IOException | RuntimeException failure) {
            return new Bootstrap(marker, null, marker ? new IOException(failure) : null);
        }
    }

    private static boolean packagedServiceMarker() {
        if (ANCHOR == null || "file".equalsIgnoreCase(ANCHOR.getProtocol())) return false;
        URL service = ProtectionResource.class.getResource(
                "/META-INF/services/cpw.mods.modlauncher.api.ITransformationService");
        if (service == null) return false;
        try (InputStream input = service.openStream()) {
            String value = new String(input.readNBytes(4097), java.nio.charset.StandardCharsets.UTF_8);
            return value.length() <= 4096 && value.contains("miku.united_as_one.core.GenesisTransformationService");
        } catch (IOException ignored) { return false; }
    }

    private record Bootstrap(boolean protectedArtifact,
                             ProtectionBootstrapDescriptor.Descriptor descriptor,
                             IOException failure) {}
}
