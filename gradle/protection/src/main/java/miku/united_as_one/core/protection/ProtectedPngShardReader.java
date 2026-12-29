package miku.united_as_one.core.protection;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.CRC32;

/** Strict PNG parser that returns only the private encrypted-data chunk. */
public final class ProtectedPngShardReader {
    private static final byte[] SIGNATURE = {(byte)137,80,78,71,13,10,26,10};
    private static final byte[] PRIVATE_TYPE = {'g','g','C','D'};
    private static final int MAX_PNG_SIZE = 128 * 1024 * 1024;
    private ProtectedPngShardReader() {}

    /** Resolve this lazy helper before Forge removes the protection JAR from the SERVICE configuration. */
    static void ensureLinked() {}

    public static byte[] read(InputStream source) throws IOException {
        if (source == null) throw new IOException("protected PNG shard is missing");
        byte[] png = source.readNBytes(MAX_PNG_SIZE + 1);
        if (png.length > MAX_PNG_SIZE) throw new IOException("protected PNG shard exceeds 128 MiB");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(png));
        if (!Arrays.equals(in.readNBytes(8), SIGNATURE)) throw new IOException("invalid protected PNG signature");
        byte[] privateData = null;
        boolean header = false, end = false;
        while (in.available() > 0) {
            int length = in.readInt();
            if (length < 0 || length > ProtectionProtocol.MAX_CONTAINER_SIZE)
                throw new IOException("invalid protected PNG chunk length");
            byte[] type = in.readNBytes(4), data = in.readNBytes(length);
            if (type.length != 4 || data.length != length) throw new EOFException("truncated protected PNG chunk");
            int expectedCrc = in.readInt();
            CRC32 crc = new CRC32(); crc.update(type); crc.update(data);
            if ((int) crc.getValue() != expectedCrc) throw new IOException("protected PNG chunk CRC mismatch");
            String name = new String(type, StandardCharsets.US_ASCII);
            if (name.equals("IHDR")) header = data.length == 13;
            if (Arrays.equals(type, PRIVATE_TYPE)) {
                if (privateData != null) throw new IOException("duplicate protected PNG data chunk");
                privateData = data;
            }
            if (name.equals("IEND")) { end = true; break; }
        }
        if (!header || !end || in.available() != 0 || privateData == null)
            throw new IOException("invalid protected PNG structure");
        return privateData;
    }
}
