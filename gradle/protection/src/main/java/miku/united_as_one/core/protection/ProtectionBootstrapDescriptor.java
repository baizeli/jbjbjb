package miku.united_as_one.core.protection;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.*;

/** Compact, field-name-free locator stored inside the bootstrap PNG. */
public final class ProtectionBootstrapDescriptor {
    private static final int MAGIC = 0x47474244; // GGBD
    private static final int FORMAT = 1;
    private static final int MAX_SIZE = 64 * 1024;
    private static final String DATA_PREFIX = "data/genius_genesis/";
    private static final String NATIVE_PREFIX = "miku/united_as_one/genesis/api/spell/eldritch/";
    private ProtectionBootstrapDescriptor() {}

    public record NativeEntry(int kind, int platform, String path, byte[] sha256) {
        public NativeEntry {
            if (kind < 1 || kind > 2) throw new IllegalArgumentException("invalid Native kind");
            if (platform != 1) throw new IllegalArgumentException("only Windows Native platform is supported");
            requirePath(path, NATIVE_PREFIX);
            sha256 = exact("sha256", sha256, 32);
        }
        @Override public byte[] sha256() { return sha256.clone(); }
    }

    public record Descriptor(int protocol, int edition, boolean probe, byte[] buildId, String modId, String modVersion,
                             String classIndex, String inventory, String signature, List<NativeEntry> natives) {
        public Descriptor {
            if (protocol != ProtectionProtocol.RESOURCE_LAYOUT_VERSION) throw new IllegalArgumentException("unsupported protection protocol");
            if (edition < 1 || edition > 2) throw new IllegalArgumentException("invalid protected edition");
            buildId = exact("buildId", buildId, 16);
            if (!"genius_genesis".equals(modId)) throw new IllegalArgumentException("invalid mod ID");
            requireText("modVersion", modVersion);
            requirePath(classIndex, DATA_PREFIX);
            requirePath(inventory, DATA_PREFIX);
            requirePath(signature, DATA_PREFIX);
            if (classIndex.equals(inventory) || classIndex.equals(signature) || inventory.equals(signature))
                throw new IllegalArgumentException("protected resource paths must be distinct");
            natives = List.copyOf(Objects.requireNonNull(natives, "natives"));
            if (natives.isEmpty() || natives.size() > 3) throw new IllegalArgumentException("invalid Native entry count");
            if (natives.stream().map(entry -> entry.kind() + ":" + entry.platform()).distinct().count() != natives.size())
                throw new IllegalArgumentException("duplicate Native kind/platform");
        }
        @Override public byte[] buildId() { return buildId.clone(); }
    }

    public static byte[] encode(Descriptor value) throws IOException {
        Objects.requireNonNull(value, "value");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC); out.writeShort(FORMAT); out.writeShort(value.protocol());
            out.writeByte(value.edition()); out.writeByte(value.probe() ? 1 : 0); out.write(value.buildId());
            writeText(out, value.modId()); writeText(out, value.modVersion());
            writeText(out, value.classIndex()); writeText(out, value.inventory()); writeText(out, value.signature());
            out.writeByte(value.natives().size());
            for (NativeEntry entry : value.natives()) {
                out.writeByte(entry.kind()); out.writeByte(entry.platform()); writeText(out, entry.path()); out.write(entry.sha256());
            }
        }
        byte[] encoded = bytes.toByteArray();
        if (encoded.length > MAX_SIZE) throw new IOException("bootstrap descriptor exceeds 64 KiB");
        return encoded;
    }

    public static Descriptor decode(byte[] encoded) throws IOException {
        if (encoded == null || encoded.length == 0 || encoded.length > MAX_SIZE)
            throw new IOException("invalid bootstrap descriptor size");
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(encoded))) {
            if (in.readInt() != MAGIC || in.readUnsignedShort() != FORMAT)
                throw new IOException("invalid bootstrap descriptor header");
            int protocol = in.readUnsignedShort(); int edition = in.readUnsignedByte();
            int flags = in.readUnsignedByte();
            if ((flags & ~1) != 0) throw new IOException("unsupported bootstrap flags");
            byte[] buildId = readExact(in, 16);
            String modId = readText(in), modVersion = readText(in);
            String classIndex = readText(in), inventory = readText(in), signature = readText(in);
            int count = in.readUnsignedByte();
            List<NativeEntry> natives = new ArrayList<>(count);
            for (int i = 0; i < count; i++)
                natives.add(new NativeEntry(in.readUnsignedByte(), in.readUnsignedByte(), readText(in), readExact(in, 32)));
            if (in.read() != -1) throw new IOException("trailing bootstrap descriptor data");
            try { return new Descriptor(protocol, edition, (flags & 1) != 0, buildId, modId, modVersion,
                    classIndex, inventory, signature, natives); }
            catch (IllegalArgumentException e) { throw new IOException("invalid bootstrap descriptor", e); }
        } catch (EOFException e) {
            throw new IOException("truncated bootstrap descriptor", e);
        }
    }

    private static void writeText(DataOutputStream out, String value) throws IOException {
        byte[] bytes = strictUtf8(value);
        out.writeShort(bytes.length); out.write(bytes);
    }
    private static String readText(DataInputStream in) throws IOException {
        int length = in.readUnsignedShort();
        if (length == 0) throw new IOException("empty bootstrap text");
        byte[] bytes = readExact(in, length);
        try { return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString(); }
        catch (CharacterCodingException e) { throw new IOException("invalid bootstrap UTF-8", e); }
    }
    private static byte[] strictUtf8(String value) {
        requireText("value", value);
        try {
            ByteBuffer encoded = StandardCharsets.UTF_8.newEncoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).encode(java.nio.CharBuffer.wrap(value));
            byte[] bytes = new byte[encoded.remaining()]; encoded.get(bytes);
            if (bytes.length > 65_535) throw new IllegalArgumentException("bootstrap text is too long");
            return bytes;
        } catch (CharacterCodingException e) { throw new IllegalArgumentException("invalid bootstrap text", e); }
    }
    private static byte[] readExact(DataInputStream in, int size) throws IOException {
        byte[] bytes = in.readNBytes(size);
        if (bytes.length != size) throw new EOFException();
        return bytes;
    }
    private static byte[] exact(String label, byte[] value, int size) {
        if (value == null || value.length != size) throw new IllegalArgumentException(label + " size");
        return value.clone();
    }
    private static void requireText(String label, String value) {
        if (value == null || value.isBlank() || value.indexOf('\0') >= 0 || value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0)
            throw new IllegalArgumentException("invalid " + label);
    }
    private static void requirePath(String value, String prefix) {
        requireText("path", value);
        if (!value.startsWith(prefix) || value.contains("..") || value.contains("//") || value.indexOf('\\') >= 0
                || !value.matches("[A-Za-z0-9_./-]+")) throw new IllegalArgumentException("invalid protected resource path");
    }
}

