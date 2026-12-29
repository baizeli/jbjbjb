package miku.united_as_one.core.protection;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Immutable class metadata index with a small bounded cache of encrypted PNG shards. */
public final class ProtectedClassIndex {
    public static final int SHARD_INDEX_MAGIC = 0x47475349; // GGSI
    private static final int MAX_RECORDS = 65_535;
    private static final int MAX_CACHE_ENTRIES = 4;
    private static final long MAX_CACHE_BYTES = 64L * 1024 * 1024;
    private final Set<String> names;
    private final Map<String, Integer> entryIndices;
    private final Map<String, byte[]> classIds;
    private final Map<String, byte[]> classSalts;
    private final Map<String, Integer> plainSizes;
    private final Map<String, byte[]> metadataHashes;
    private final Map<String, Location> locations;
    private final String buildId;
    private final byte[] containerId;
    private final ShardSource source;
    private final LinkedHashMap<String, byte[]> cache = new LinkedHashMap<>(8, 0.75f, true);
    private long cacheBytes;

    @FunctionalInterface public interface ShardSource { InputStream open(String path) throws IOException; }
    private record Location(int type, String path, int offset, int length) {}

    private ProtectedClassIndex(Map<String, Integer> entryIndices, Map<String, byte[]> classIds,
                                Map<String, byte[]> classSalts, Map<String, Integer> plainSizes,
                                Map<String, byte[]> metadataHashes, Map<String, Location> locations,
                                String buildId, byte[] containerId, ShardSource source) {
        this.names = Collections.unmodifiableSet(new LinkedHashSet<>(entryIndices.keySet()));
        this.entryIndices = Collections.unmodifiableMap(new LinkedHashMap<>(entryIndices));
        this.classIds = immutableByteMap(classIds);
        this.classSalts = immutableByteMap(classSalts);
        this.plainSizes = Collections.unmodifiableMap(new LinkedHashMap<>(plainSizes));
        this.metadataHashes = immutableByteMap(metadataHashes);
        this.locations = Collections.unmodifiableMap(new LinkedHashMap<>(locations));
        this.buildId = buildId;
        this.containerId = containerId.clone();
        this.source = Objects.requireNonNull(source, "source");
    }

    public static ProtectedClassIndex load(InputStream index) throws IOException {
        return load(index, path -> ProtectionResource.open("/" + path));
    }

    public static ProtectedClassIndex load(InputStream source, ShardSource shardSource) throws IOException {
        if (source == null) throw new NullPointerException("source");
        CountingInputStream counted = new CountingInputStream(new BufferedInputStream(source),
                ProtectionProtocol.MAX_CONTAINER_SIZE);
        DataInputStream in = new DataInputStream(counted);
        if (in.readInt() != SHARD_INDEX_MAGIC) throw new IOException("invalid protected shard index magic");
        if (in.readUnsignedShort() != ProtectionProtocol.VERSION || in.readUnsignedShort() != 1)
            throw new IOException("unsupported protected shard index protocol");
        String buildId = HexFormat.of().formatHex(readExact(in, ProtectionProtocol.BUILD_ID_SIZE, "build identifier"));
        byte[] containerId = readExact(in, ProtectionProtocol.CONTAINER_ID_SIZE, "container identifier");
        int count = in.readInt();
        if (count < 0 || count > MAX_RECORDS) throw new IOException("invalid protected class count");
        Map<String, Integer> indices = new LinkedHashMap<>();
        Map<String, byte[]> classIds = new LinkedHashMap<>(), classSalts = new LinkedHashMap<>(), metadataHashes = new LinkedHashMap<>();
        Map<String, Integer> plainSizes = new LinkedHashMap<>();
        Map<String, Location> locations = new LinkedHashMap<>();
        Set<String> uniqueClassIds = new HashSet<>();
        Map<String, List<long[]>> ranges = new HashMap<>();
        for (int i = 0; i < count; i++) {
            int nameLength = in.readUnsignedShort();
            if (nameLength < 1) throw new IOException("invalid protected class name");
            String name = decodeUtf8(readExact(in, nameLength, "class name"));
            try { ProtectionProtocol.validateInternalName(name); }
            catch (IllegalArgumentException e) { throw new IOException("invalid protected class name", e); }
            int version = in.readUnsignedShort();
            if (version != ProtectionProtocol.CLASS_VERSION) throw new IOException("unsupported class-file version: " + version);
            byte[] classId = readExact(in, ProtectionProtocol.CLASS_ID_SIZE, "class identifier");
            if (!uniqueClassIds.add(Base64.getEncoder().encodeToString(classId)))
                throw new IOException("duplicate protected class identifier");
            byte[] classSalt = readExact(in, ProtectionProtocol.CLASS_SALT_SIZE, "class salt");
            int plainSize = in.readInt();
            if (plainSize < 0 || plainSize > ProtectionProtocol.MAX_CLASS_CIPHERTEXT_SIZE - ProtectionProtocol.GCM_TAG_SIZE)
                throw new IOException("invalid protected class plaintext length");
            byte[] metadataHash = readExact(in, ProtectionProtocol.METADATA_HASH_SIZE, "metadata hash");
            int carrierType = in.readUnsignedByte();
            if (carrierType < 1 || carrierType > 3 || in.readUnsignedByte() != 0)
                throw new IOException("invalid protected carrier type");
            int pathLength = in.readUnsignedShort();
            String path = decodeUtf8(readExact(in, pathLength, "shard path"));
            String expectedPrefix = carrierType == 1 ? "assets/genius_genesis/textures/misc/"
                    : "assets/genius_genesis/shaders/include/";
            String expectedSuffix = carrierType == 1 ? ".png" : carrierType == 2 ? ".vsh" : ".fsh";
            if (!path.startsWith(expectedPrefix) || !path.endsWith(expectedSuffix)
                    || !path.matches("assets/genius_genesis/[\\p{L}\\p{N}_./-]+"))
                throw new IOException("invalid protected carrier path");
            int offset = in.readInt(), length = in.readInt();
            if (offset < 0 || length < 32 || length > ProtectionProtocol.MAX_CLASS_CIPHERTEXT_SIZE + 16
                    || (long) offset + length > ProtectionProtocol.MAX_CONTAINER_SIZE)
                throw new IOException("invalid protected shard location");
            long end = (long) offset + length;
            List<long[]> pathRanges = ranges.computeIfAbsent(path, ignored -> new ArrayList<>());
            if (pathRanges.stream().anyMatch(range -> offset < range[1] && end > range[0]))
                throw new IOException("overlapping protected shard locations");
            pathRanges.add(new long[]{offset, end});
            if (indices.put(name, i) != null) throw new IOException("duplicate protected class: " + name);
            classIds.put(name, classId); classSalts.put(name, classSalt);
            plainSizes.put(name, plainSize); metadataHashes.put(name, metadataHash);
            locations.put(name, new Location(carrierType, path, offset, length));
        }
        if (in.read() != -1) throw new IOException("trailing protected shard index data");
        return new ProtectedClassIndex(indices, classIds, classSalts, plainSizes, metadataHashes,
                locations, buildId, containerId, shardSource);
    }

    public byte[] encryptedRecord(String internalName) {
        Location location = locations.get(internalName);
        if (location == null) throw missing(internalName);
        try {
            byte[] shard = shard(location.type(), location.path());
            if ((long) location.offset() + location.length() > shard.length)
                throw new IOException("protected class lies outside its PNG shard");
            byte[] payload = Arrays.copyOfRange(shard, location.offset(), location.offset() + location.length());
            if (ByteBuffer.wrap(payload, 12, 4).getInt() != payload.length - 16)
                throw new IOException("invalid protected class payload length");
            return payload;
        } catch (IOException e) {
            throw new ProtectionException("unable to read protected class shard: " + internalName, e);
        }
    }

    private synchronized byte[] shard(int type, String path) throws IOException {
        String cacheKey = type + ":" + path;
        byte[] found = cache.get(cacheKey);
        if (found != null) return found;
        byte[] loaded;
        try (InputStream input = source.open(path)) {
            loaded = type == 1 ? ProtectedPngShardReader.read(input) : ProtectedGlslCarrierReader.read(input);
        }
        if (loaded.length <= MAX_CACHE_BYTES) {
            cache.put(cacheKey, loaded); cacheBytes += loaded.length;
            Iterator<Map.Entry<String, byte[]>> iterator = cache.entrySet().iterator();
            while (cache.size() > MAX_CACHE_ENTRIES || cacheBytes > MAX_CACHE_BYTES) {
                Map.Entry<String, byte[]> eldest = iterator.next();
                cacheBytes -= eldest.getValue().length; iterator.remove();
            }
        }
        return loaded;
    }

    public Set<String> internalNames() { return names; }
    public String buildId() { return buildId; }
    public byte[] containerId() { return containerId.clone(); }
    public int entryIndex(String name) { return integer(entryIndices, name); }
    public byte[] classId(String name) { return bytes(classIds, name); }
    public byte[] classSalt(String name) { return bytes(classSalts, name); }
    public byte[] metadataHash(String name) { return bytes(metadataHashes, name); }
    public int plainSize(String name) { return integer(plainSizes, name); }
    public Set<String> dottedNames() {
        return names.stream().map(name -> name.replace('/', '.')).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private static ProtectionException missing(String name) { return new ProtectionException("missing protected class: " + name); }
    private static int integer(Map<String, Integer> source, String name) {
        Integer value = source.get(name); if (value == null) throw missing(name); return value;
    }
    private static byte[] bytes(Map<String, byte[]> source, String name) {
        byte[] value = source.get(name); if (value == null) throw missing(name); return value.clone();
    }
    private static Map<String, byte[]> immutableByteMap(Map<String, byte[]> source) {
        Map<String, byte[]> copy = new LinkedHashMap<>(); source.forEach((name, value) -> copy.put(name, value.clone()));
        return Collections.unmodifiableMap(copy);
    }
    private static byte[] readExact(DataInputStream in, int length, String label) throws IOException {
        byte[] bytes = in.readNBytes(length);
        if (bytes.length != length) throw new EOFException("truncated protected " + label);
        return bytes;
    }
    private static String decodeUtf8(byte[] value) throws IOException {
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(value)).toString();
        } catch (CharacterCodingException e) { throw new IOException("malformed UTF-8 protected metadata", e); }
    }
    private static final class CountingInputStream extends FilterInputStream {
        private final long maximum; private long count;
        private CountingInputStream(InputStream input, long maximum) { super(input); this.maximum = maximum; }
        @Override public int read() throws IOException { int value = super.read(); if (value >= 0) add(1); return value; }
        @Override public int read(byte[] value, int offset, int length) throws IOException {
            int read = super.read(value, offset, length); if (read > 0) add(read); return read;
        }
        private void add(int amount) throws IOException {
            count += amount; if (count > maximum) throw new IOException("protected shard index exceeds 512 MiB");
        }
    }
}
