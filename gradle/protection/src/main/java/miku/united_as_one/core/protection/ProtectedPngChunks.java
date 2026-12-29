package miku.united_as_one.core.protection;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.CRC32;

/** Strict codec for the single private record envelope stored in a carrier PNG. */
public final class ProtectedPngChunks {
    public static final int BOOTSTRAP = 1;
    public static final int CLASS_DATA = 2;
    public static final int TEXTURE_DATA = 3;
    private static final byte[] PNG = {(byte)137,80,78,71,13,10,26,10};
    private static final byte[] TYPE = {'g','g','C','d'};
    private static final int MAGIC = 0x47474333; // GGC3
    private static final int FORMAT = 1;
    private static final int MAX_PNG = 128 * 1024 * 1024;
    private ProtectedPngChunks() {}

    public static byte[] replace(byte[] png, Map<Integer, byte[]> records) throws IOException {
        return update(png, records, false);
    }

    public static byte[] merge(byte[] png, Map<Integer, byte[]> records) throws IOException {
        return update(png, records, true);
    }

    private static byte[] update(byte[] png, Map<Integer, byte[]> additions, boolean merge) throws IOException {
        Parsed parsed = parse(png, false);
        Map<Integer, byte[]> records = new LinkedHashMap<>(parsed.records());
        if (!merge && !records.isEmpty()) throw new IOException("PNG already contains protected records");
        for (var entry : additions.entrySet())
            if (records.putIfAbsent(entry.getKey(), entry.getValue()) != null)
                throw new IOException("duplicate protected record kind");
        byte[] envelope = envelope(records);
        try {
            ByteArrayOutputStream result = new ByteArrayOutputStream(png.length + envelope.length + 12);
            result.write(PNG);
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(png, PNG.length, png.length - PNG.length))) {
                while (in.available() > 0) {
                    int length = in.readInt(); byte[] type = readExact(in, 4); byte[] data = readExact(in, length);
                    int crc = in.readInt();
                    if (Arrays.equals(type, TYPE)) continue;
                    if (Arrays.equals(type, "IEND".getBytes(StandardCharsets.US_ASCII))) writeChunk(result, TYPE, envelope);
                    DataOutputStream out = new DataOutputStream(result);
                    out.writeInt(length); out.write(type); out.write(data); out.writeInt(crc);
                }
            }
            return result.toByteArray();
        } finally { Arrays.fill(envelope, (byte) 0); }
    }

    public static Map<Integer, byte[]> read(byte[] png) throws IOException {
        Parsed parsed = parse(png, true);
        if (parsed.records().isEmpty()) throw new IOException("protected PNG record is missing");
        return parsed.records();
    }

    public static Map<Integer, byte[]> readOptional(byte[] png) throws IOException {
        return parse(png, false).records();
    }

    private static Parsed parse(byte[] png, boolean requirePrivate) throws IOException {
        if (png == null || png.length < PNG.length || png.length > MAX_PNG) throw new IOException("invalid PNG size");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(png));
        if (!Arrays.equals(readExact(in, PNG.length), PNG)) throw new IOException("invalid PNG signature");
        boolean ihdr = false, idat = false, iend = false;
        Map<Integer, byte[]> records = Map.of();
        while (in.available() > 0) {
            int length = in.readInt();
            if (length < 0 || length > MAX_PNG) throw new IOException("invalid PNG chunk length");
            byte[] type = readExact(in, 4), data = readExact(in, length); int expected = in.readInt();
            CRC32 crc = new CRC32(); crc.update(type); crc.update(data);
            if ((int) crc.getValue() != expected) throw new IOException("PNG chunk CRC mismatch");
            String name = new String(type, StandardCharsets.US_ASCII);
            if (name.equals("IHDR")) {
                if (ihdr || idat || length != 13) throw new IOException("invalid PNG IHDR");
                ihdr = true;
            } else if (name.equals("IDAT")) {
                if (!ihdr || iend) throw new IOException("invalid PNG IDAT");
                idat = true;
            } else if (Arrays.equals(type, TYPE)) {
                if (!records.isEmpty()) throw new IOException("duplicate protected PNG chunk");
                records = decodeEnvelope(data);
            } else if (name.equals("IEND")) {
                if (!ihdr || !idat || iend || length != 0 || in.available() != 0) throw new IOException("invalid PNG end");
                iend = true;
            }
        }
        if (!ihdr || !idat || !iend || (requirePrivate && records.isEmpty())) throw new IOException("incomplete PNG");
        return new Parsed(records);
    }

    private static byte[] envelope(Map<Integer, byte[]> records) throws IOException {
        if (records == null || records.isEmpty() || records.size() > 3) throw new IOException("invalid protected record count");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC); out.writeShort(FORMAT); out.writeShort(records.size());
            for (var entry : records.entrySet()) {
                requireKind(entry.getKey()); byte[] value = Objects.requireNonNull(entry.getValue(), "record");
                if (value.length > ProtectionProtocol.MAX_CONTAINER_SIZE) throw new IOException("protected PNG record is too large");
                out.writeByte(entry.getKey()); out.writeByte(0); out.writeShort(0); out.writeInt(value.length); out.write(value);
            }
        }
        return bytes.toByteArray();
    }
    private static Map<Integer, byte[]> decodeEnvelope(byte[] encoded) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(encoded))) {
            if (in.readInt() != MAGIC || in.readUnsignedShort() != FORMAT) throw new IOException("invalid protected PNG envelope");
            int count = in.readUnsignedShort();
            if (count < 1 || count > 3) throw new IOException("invalid protected record count");
            Map<Integer, byte[]> records = new LinkedHashMap<>();
            for (int i = 0; i < count; i++) {
                int kind = in.readUnsignedByte(); requireKind(kind);
                if (in.readUnsignedByte() != 0 || in.readUnsignedShort() != 0) throw new IOException("unsupported protected record flags");
                int length = in.readInt();
                if (length < 0 || length > ProtectionProtocol.MAX_CONTAINER_SIZE) throw new IOException("invalid protected record length");
                byte[] value = readExact(in, length);
                if (records.put(kind, value) != null) throw new IOException("duplicate protected record kind");
            }
            if (in.read() != -1) throw new IOException("trailing protected PNG data");
            return Collections.unmodifiableMap(records);
        } catch (EOFException e) { throw new IOException("truncated protected PNG data", e); }
    }
    private static void requireKind(int kind) throws IOException {
        if (kind < BOOTSTRAP || kind > TEXTURE_DATA) throw new IOException("unknown protected record kind");
    }
    private static byte[] readExact(DataInputStream in, int size) throws IOException {
        byte[] value = in.readNBytes(size);
        if (value.length != size) throw new EOFException();
        return value;
    }
    private static void writeChunk(OutputStream target, byte[] type, byte[] data) throws IOException {
        DataOutputStream out = new DataOutputStream(target); out.writeInt(data.length); out.write(type); out.write(data);
        CRC32 crc = new CRC32(); crc.update(type); crc.update(data); out.writeInt((int) crc.getValue());
    }
    private record Parsed(Map<Integer, byte[]> records) {}
}

