package miku.united_as_one.core.protection;

import cpw.mods.modlauncher.Launcher;
import cpw.mods.modlauncher.api.IModuleLayerManager;
import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;

/** Keeps logical PNG names for atlas discovery and resource-pack override priority. */
public final class NativeTextureResources {
    private static final byte[] PNG = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
    private static volatile Method decoder;
    private NativeTextureResources() {}

    public static InputStream open(InputStream original) throws IOException {
        PushbackInputStream input = new PushbackInputStream(original, PNG.length);
        try {
            byte[] prefix = input.readNBytes(PNG.length);
            if (!Arrays.equals(prefix, PNG)) {
                input.unread(prefix);
                return input;
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            bytes.write(prefix); input.transferTo(bytes); input.close();
            byte[] carrier = bytes.toByteArray();
            Map<Integer, byte[]> records = ProtectedPngChunks.readOptional(carrier);
            byte[] record = records.get(ProtectedPngChunks.TEXTURE_DATA);
            if (record == null)
                return new ByteArrayInputStream(carrier);
            String path = ProtectedTextureRecord.path(record);
            validatePath(path);
            byte[] png = decodeInServiceLayer(carrier, path);
            byte[] signature = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
            if (png.length < 8 || !Arrays.equals(Arrays.copyOf(png, 8), signature)) {
                Arrays.fill(png, (byte) 0);
                throw new IOException("authenticated texture is not PNG");
            }
            return new ClearingStream(png);
        } catch (IOException | RuntimeException | LinkageError failure) {
            try { input.close(); } catch (IOException close) { failure.addSuppressed(close); }
            throw failure;
        }
    }

    public static void validatePath(String path) throws IOException {
        if (path == null || !path.matches("assets/genius_genesis/textures/[\\p{L}\\p{N}_./-]+\\.png")
                || path.contains("..") || path.contains("//")) throw new IOException("invalid protected texture path");
    }

    private static byte[] decodeInServiceLayer(byte[] carrier, String path) throws IOException {
        try {
            Method method = decoder;
            if (method == null) {
                synchronized (NativeTextureResources.class) {
                    method = decoder;
                    if (method == null) {
                        if (Launcher.INSTANCE == null) throw new IOException("ModLauncher is not active");
                        ModuleLayer layer = Launcher.INSTANCE.findLayerManager().orElseThrow()
                                .getLayer(IModuleLayerManager.Layer.SERVICE).orElseThrow();
                        for (Module module : layer.modules()) {
                            if (!module.getPackages().contains("miku.united_as_one.core.protection")) continue;
                            Class<?> runtime = Class.forName(module, "miku.united_as_one.core.protection.ProtectionRuntime");
                            if (runtime != null) { method = runtime.getMethod("decodeTexture", byte[].class, String.class); break; }
                        }
                        if (method == null) throw new IOException("Native protection service layer is missing");
                        decoder = method;
                    }
                }
            }
            return (byte[]) method.invoke(null, carrier, path);
        } catch (InvocationTargetException e) {
            throw new IOException("Native texture authentication failed", e.getCause());
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IOException("cannot call Native texture service", e);
        }
    }


    private static final class ClearingStream extends ByteArrayInputStream {
        private ClearingStream(byte[] bytes) { super(bytes); }
        @Override public synchronized void close() { Arrays.fill(buf, (byte) 0); pos = count; mark = count; }
    }
}
