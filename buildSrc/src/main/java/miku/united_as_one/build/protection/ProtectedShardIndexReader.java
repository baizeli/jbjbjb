package miku.united_as_one.build.protection;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Build-time verification parser for classes.idx and its referenced PNG shards. */
final class ProtectedShardIndexReader {
    @FunctionalInterface interface ShardLoader { byte[] load(String path) throws IOException; }
    record Result(String buildId, byte[] containerId, Map<String, ProtectedRecord> records,
                  Set<String> shardPaths) {}
    private ProtectedShardIndexReader() {}

    static Result read(byte[] encoded, String modId, String modVersion, String expectedBuildId,
                       ShardLoader loader) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(encoded));
        if (in.readInt() != ContainerFormat.SHARD_INDEX_MAGIC
                || in.readUnsignedShort() != ContainerFormat.VERSION || in.readUnsignedShort() != 1)
            throw new IOException("invalid protected shard index header");
        String buildId = ContainerFormat.buildId(in.readNBytes(ContainerFormat.BUILD_ID_SIZE));
        if (!buildId.equals(expectedBuildId)) throw new IOException("protected shard build identifier mismatch");
        byte[] containerId = exact(in, ContainerFormat.CONTAINER_ID_SIZE);
        int count = in.readInt();
        if (count < 0 || count > ContainerFormat.MAX_RECORDS) throw new IOException("invalid protected shard count");
        Map<String, ProtectedRecord> records = new LinkedHashMap<>();
        Map<String, byte[]> chunks = new HashMap<>();
        Set<String> paths = new HashSet<>(), classIds = new HashSet<>(), nonces = new HashSet<>();
        Map<String, List<long[]>> ranges = new HashMap<>();
        for (int index = 0; index < count; index++) {
            int nameLength = in.readUnsignedShort();
            String name = new String(exact(in, nameLength), StandardCharsets.UTF_8);
            try { ContainerFormat.validateInternalName(name); }
            catch (IllegalArgumentException e) { throw new IOException("invalid protected class name", e); }
            int classVersion = in.readUnsignedShort();
            if (classVersion != ContainerFormat.CLASS_VERSION) throw new IOException("invalid protected class version");
            byte[] classId = exact(in, ContainerFormat.CLASS_ID_SIZE);
            if (!classIds.add(Base64.getEncoder().encodeToString(classId))) throw new IOException("duplicate ClassId");
            byte[] classSalt = exact(in, ContainerFormat.CLASS_SALT_SIZE);
            int plainSize = in.readInt();
            if (plainSize < 0 || plainSize > ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE - ContainerFormat.GCM_TAG_SIZE)
                throw new IOException("invalid protected plaintext length");
            byte[] metadataHash = exact(in, ContainerFormat.METADATA_HASH_SIZE);
            if (!MessageDigest.isEqual(metadataHash, ContainerFormat.metadataHash(modId, modVersion, name)))
                throw new IOException("protected metadata hash mismatch");
            int carrierType = in.readUnsignedByte();
            if (carrierType < ProtectedPngShardWriter.CARRIER_PNG || carrierType > ProtectedPngShardWriter.CARRIER_FSH
                    || in.readUnsignedByte() != 0) throw new IOException("invalid protected carrier type");
            int pathLength = in.readUnsignedShort();
            String path = new String(exact(in, pathLength), StandardCharsets.UTF_8);
            String expectedSuffix = carrierType == ProtectedPngShardWriter.CARRIER_PNG ? ".png"
                    : carrierType == ProtectedPngShardWriter.CARRIER_VSH ? ".vsh" : ".fsh";
            String expectedPrefix = carrierType == ProtectedPngShardWriter.CARRIER_PNG
                    ? "assets/genius_genesis/textures/misc/" : "assets/genius_genesis/shaders/include/";
            if (!path.startsWith(expectedPrefix) || !path.endsWith(expectedSuffix)
                    || !path.matches("assets/genius_genesis/[\\p{L}\\p{N}_./-]+"))
                throw new IOException("invalid protected carrier path");
            int offset = in.readInt(), length = in.readInt();
            if (offset < 0 || length < 32 || length > ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE + 16)
                throw new IOException("invalid protected PNG location");
            long end = (long) offset + length;
            List<long[]> pathRanges = ranges.computeIfAbsent(path, ignored -> new ArrayList<>());
            if (pathRanges.stream().anyMatch(range -> offset < range[1] && end > range[0]))
                throw new IOException("overlapping protected PNG locations");
            pathRanges.add(new long[]{offset, end});
            byte[] chunk = chunks.get(path);
            if (chunk == null) {
                byte[] carrier = loader.load(path);
                chunk = carrierType == ProtectedPngShardWriter.CARRIER_PNG
                        ? ProtectedPngShardWriter.readPrivateChunk(carrier) : ProtectedGlslCarrier.read(carrier);
                chunks.put(path, chunk); paths.add(path);
            }
            if ((long) offset + length > chunk.length) throw new IOException("protected PNG location exceeds chunk");
            byte[] payload = Arrays.copyOfRange(chunk, offset, offset + length);
            int cipherLength = ByteBuffer.wrap(payload, 12, 4).getInt();
            if (cipherLength != payload.length - 16 || cipherLength != plainSize + ContainerFormat.GCM_TAG_SIZE)
                throw new IOException("protected PNG payload size mismatch");
            byte[] nonce = Arrays.copyOf(payload, 12);
            if (!nonces.add(Base64.getEncoder().encodeToString(nonce))) throw new IOException("duplicate protected nonce");
            byte[] ciphertext = Arrays.copyOfRange(payload, 16, payload.length);
            if (records.put(name, new ProtectedRecord(name, classVersion, index, classId, classSalt,
                    plainSize, metadataHash, nonce, ciphertext)) != null)
                throw new IOException("duplicate protected class");
        }
        if (in.read() != -1) throw new IOException("trailing protected shard index data");
        return new Result(buildId, containerId.clone(), Collections.unmodifiableMap(records), Set.copyOf(paths));
    }

    private static byte[] exact(DataInputStream in, int length) throws IOException {
        if (length < 1 || length > 65_535) throw new IOException("invalid protected metadata length");
        byte[] value = in.readNBytes(length);
        if (value.length != length) throw new EOFException("truncated protected shard index");
        return value;
    }
}
