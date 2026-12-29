package miku.united_as_one.build.protection;

import java.io.IOException;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.Set;

/** Static ABI checks supplement, but cannot replace, execution of the JNI self-test. */
public final class NativeBinary {
    private NativeBinary() {}
    public static String hash(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    public static void validate(byte[] bytes, boolean windows, String buildId) throws IOException {
        if (bytes.length < 128 || bytes.length > 64 * 1024 * 1024) throw new IOException("invalid Native binary size");
        ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if (windows) {
            int pe = b.getInt(0x3c);
            if (b.getShort(0) != 0x5a4d || pe < 64 || pe > bytes.length - 26 || b.getInt(pe) != 0x4550
                    || Short.toUnsignedInt(b.getShort(pe + 4)) != 0x8664 || b.getShort(pe + 24) != 0x20b)
                throw new IOException("expected a Windows x86-64 PE DLL");
        } else if (b.getInt(0) != 0x464c457f || bytes[4] != 2 || bytes[5] != 1
                || b.getShort(16) != 3 || b.getShort(18) != 62) {
            throw new IOException("expected a Linux x86-64 ELF shared library");
        }
        if (buildId != null && !new String(bytes, StandardCharsets.ISO_8859_1).contains(buildId))
            throw new IOException("Native binary build identifier mismatch");
    }

    /** Reads the public export names from a PE32+ image without executing it. */
    public static Set<String> peExportNames(byte[] bytes) throws IOException {
        validate(bytes, true, null);
        ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int pe = b.getInt(0x3c), optional = pe + 24;
        int sectionCount = Short.toUnsignedInt(b.getShort(pe + 6));
        int optionalSize = Short.toUnsignedInt(b.getShort(pe + 20));
        long exportRva = Integer.toUnsignedLong(b.getInt(optional + 112));
        if (exportRva == 0) return Set.of();
        int export = rvaOffset(b, pe + 24 + optionalSize, sectionCount, exportRva);
        long nameCount = Integer.toUnsignedLong(b.getInt(export + 24));
        if (nameCount > 4096) throw new IOException("unreasonable PE export count");
        int names = rvaOffset(b, pe + 24 + optionalSize, sectionCount,
                Integer.toUnsignedLong(b.getInt(export + 32)));
        Set<String> result = new LinkedHashSet<>();
        for (int i = 0; i < nameCount; i++) {
            long nameRva = Integer.toUnsignedLong(b.getInt(names + i * 4));
            int at = rvaOffset(b, pe + 24 + optionalSize, sectionCount, nameRva);
            int end = at;
            while (end < bytes.length && bytes[end] != 0 && end - at <= 512) end++;
            if (end == bytes.length || end - at > 512) throw new IOException("invalid PE export name");
            result.add(new String(bytes, at, end - at, StandardCharsets.US_ASCII));
        }
        return Set.copyOf(result);
    }

    private static int rvaOffset(ByteBuffer b, int sections, int count, long rva) throws IOException {
        for (int i = 0; i < count; i++) {
            int s = sections + i * 40;
            if (s < 0 || s > b.capacity() - 40) throw new IOException("truncated PE section table");
            long virtualSize = Integer.toUnsignedLong(b.getInt(s + 8));
            long virtualAddress = Integer.toUnsignedLong(b.getInt(s + 12));
            long rawSize = Integer.toUnsignedLong(b.getInt(s + 16));
            long raw = Integer.toUnsignedLong(b.getInt(s + 20));
            long span = Math.max(virtualSize, rawSize);
            if (rva >= virtualAddress && rva < virtualAddress + span) {
                long offset = raw + rva - virtualAddress;
                if (offset < 0 || offset >= b.capacity()) throw new IOException("PE RVA outside file");
                return (int) offset;
            }
        }
        throw new IOException("unmapped PE RVA");
    }
}
