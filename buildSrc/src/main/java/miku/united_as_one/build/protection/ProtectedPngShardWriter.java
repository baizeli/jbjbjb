package miku.united_as_one.build.protection;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

/** Stores encrypted class payloads in private ancillary chunks of ordinary project textures. */
public final class ProtectedPngShardWriter {
    public static final String COVER_PREFIX = "assets/genius_genesis/textures/misc/";
    static final int CARRIER_PNG = 1, CARRIER_VSH = 2, CARRIER_FSH = 3;
    private static final byte[] SIGNATURE = {(byte)137,80,78,71,13,10,26,10};
    private static final byte[] PRIVATE_TYPE = {'g','g','C','D'};
    private ProtectedPngShardWriter() {}

    public static String randomIndexPath(String modId, SecureRandom random) {
        if (!modId.matches("[a-z0-9_.-]+")) throw new IllegalArgumentException("invalid mod ID");
        byte[] id = new byte[16]; random.nextBytes(id);
        return "data/" + modId + "/" + HexFormat.of().formatHex(id) + "/classes.idx";
    }

    public record Result(byte[] index, Map<String, byte[]> shards) {
        public Result {
            index = index.clone();
            Map<String, byte[]> copy = new LinkedHashMap<>();
            shards.forEach((name, bytes) -> copy.put(name, bytes.clone()));
            shards = Collections.unmodifiableMap(copy);
        }
        @Override public byte[] index() { return index.clone(); }
        @Override public Map<String, byte[]> shards() {
            Map<String, byte[]> copy = new LinkedHashMap<>();
            shards.forEach((name, bytes) -> copy.put(name, bytes.clone()));
            return Collections.unmodifiableMap(copy);
        }
    }

    public static Result write(byte[] encodedContainer, String modId, String modVersion,
                               SecureRandom random, Map<String, byte[]> covers) throws IOException {
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(covers, "covers");
        if (covers.size() < 8) throw new IOException("at least 8 misc PNG covers are required");
        ProtectedContainer container = ProtectedContainerReader.read(encodedContainer, modId, modVersion);
        int shardCount = Math.min(covers.size(), container.names().size());
        List<String> paths = new ArrayList<>(covers.keySet());
        for (String path : paths)
            if (!path.startsWith(COVER_PREFIX) || !path.matches(
                    "assets/genius_genesis/textures/misc/[\\p{L}\\p{N}_./-]+\\.png"))
                throw new IOException("invalid protected PNG cover path: " + path);
        Collections.shuffle(paths, random);
        paths = new ArrayList<>(paths.subList(0, shardCount));
        List<ByteArrayOutputStream> chunks = new ArrayList<>(shardCount);
        for (int i = 0; i < shardCount; i++) chunks.add(new ByteArrayOutputStream());
        int glslTarget = container.names().size() / 10;
        List<String> shuffledNames = new ArrayList<>(container.names());
        Collections.shuffle(shuffledNames, random);
        Set<String> glslNames = new HashSet<>(shuffledNames.subList(0, glslTarget));
        int glslCount = Math.min(4, Math.max(1, glslTarget));
        List<ByteArrayOutputStream> glslChunks = new ArrayList<>();
        List<String> glslPaths = new ArrayList<>();
        for (int i = 0; i < glslCount; i++) {
            glslChunks.add(new ByteArrayOutputStream());
            byte[] suffix = new byte[5]; random.nextBytes(suffix);
            glslPaths.add("assets/genius_genesis/shaders/include/fog_math_"
                    + HexFormat.of().formatHex(suffix) + (i % 2 == 0 ? ".vsh" : ".fsh"));
        }
        Map<String, Location> locations = new LinkedHashMap<>();
        int ordinal = 0, glslOrdinal = 0;
        for (String name : container.names()) {
            byte[] payload = container.record(name).encodedPayload();
            if (glslNames.contains(name)) {
                int shard = glslOrdinal++ % glslCount;
                ByteArrayOutputStream chunk = glslChunks.get(shard);
                if (chunk.size() + payload.length <= 2 * 1024 * 1024) {
                    int offset = chunk.size(); chunk.write(payload);
                    locations.put(name, new Location(shard % 2 == 0 ? CARRIER_VSH : CARRIER_FSH,
                            glslPaths.get(shard), offset, payload.length));
                    continue;
                }
            }
            int shard = ordinal++ % shardCount;
            ByteArrayOutputStream chunk = chunks.get(shard);
            int offset = chunk.size(); chunk.write(payload);
            locations.put(name, new Location(CARRIER_PNG, paths.get(shard), offset, payload.length));
        }
        Map<String, byte[]> pngs = new LinkedHashMap<>();
        for (int i = 0; i < shardCount; i++)
            pngs.put(paths.get(i), png(covers.get(paths.get(i)), chunks.get(i).toByteArray()));
        for (int i = 0; i < glslCount; i++) if (glslChunks.get(i).size() > 0)
            pngs.put(glslPaths.get(i), ProtectedGlslCarrier.write(
                    i % 2 == 0 ? ProtectedGlslCarrier.Stage.VERTEX : ProtectedGlslCarrier.Stage.FRAGMENT,
                    glslChunks.get(i).toByteArray(), random));
        return new Result(index(container, locations), pngs);
    }

    private static byte[] index(ProtectedContainer container, Map<String, Location> locations) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(ContainerFormat.SHARD_INDEX_MAGIC);
        out.writeShort(ContainerFormat.VERSION); out.writeShort(1);
        out.write(ContainerFormat.buildIdBytes(container.buildId()));
        out.write(container.containerId()); out.writeInt(container.names().size());
        for (String name : container.names()) {
            ProtectedRecord record = container.record(name);
            byte[] encodedName = ContainerFormat.utf8("internalName", name);
            Location location = locations.get(name);
            byte[] path = ContainerFormat.utf8("shardPath", location.path());
            out.writeShort(encodedName.length); out.write(encodedName);
            out.writeShort(record.classVersion()); out.write(record.classId()); out.write(record.classSalt());
            out.writeInt(record.plainSize()); out.write(record.metadataHash());
            out.writeByte(location.type()); out.writeByte(0); out.writeShort(path.length); out.write(path);
            out.writeInt(location.offset()); out.writeInt(location.length());
        }
        out.flush();
        return bytes.toByteArray();
    }

    static byte[] png(byte[] privateData) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.write(SIGNATURE);
        ByteArrayOutputStream header = new ByteArrayOutputStream();
        DataOutputStream ihdr = new DataOutputStream(header);
        ihdr.writeInt(1); ihdr.writeInt(1); ihdr.writeByte(8); ihdr.writeByte(6);
        ihdr.writeByte(0); ihdr.writeByte(0); ihdr.writeByte(0);
        writeChunk(bytes, "IHDR".getBytes(StandardCharsets.US_ASCII), header.toByteArray());
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(compressed)) {
            deflater.write(new byte[]{0, 0, 0, 0, 0});
        }
        writeChunk(bytes, "IDAT".getBytes(StandardCharsets.US_ASCII), compressed.toByteArray());
        writeChunk(bytes, PRIVATE_TYPE, privateData);
        writeChunk(bytes, "IEND".getBytes(StandardCharsets.US_ASCII), new byte[0]);
        return bytes.toByteArray();
    }

    static byte[] png(byte[] cover, byte[] privateData) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(cover));
        if (!Arrays.equals(in.readNBytes(8), SIGNATURE)) throw new IOException("invalid PNG cover signature");
        ByteArrayOutputStream result = new ByteArrayOutputStream(cover.length + privateData.length + 12);
        result.write(SIGNATURE);
        boolean header = false, imageData = false, end = false;
        while (in.available() > 0) {
            int length = in.readInt();
            if (length < 0 || length > ContainerFormat.MAX_CONTAINER_SIZE) throw new IOException("invalid PNG cover chunk length");
            byte[] type = in.readNBytes(4), data = in.readNBytes(length);
            if (type.length != 4 || data.length != length) throw new EOFException("truncated PNG cover chunk");
            int crc = in.readInt();
            CRC32 checksum = new CRC32(); checksum.update(type); checksum.update(data);
            if ((int) checksum.getValue() != crc) throw new IOException("PNG cover chunk CRC mismatch");
            String name = new String(type, StandardCharsets.US_ASCII);
            if (Arrays.equals(type, PRIVATE_TYPE)) throw new IOException("PNG cover already contains protected data");
            if (name.equals("IHDR")) header = data.length == 13;
            if (name.equals("IDAT")) imageData = true;
            if (name.equals("IEND")) {
                if (data.length != 0 || in.available() != 0) throw new IOException("invalid PNG cover end");
                writeChunk(result, PRIVATE_TYPE, privateData);
                end = true;
            }
            writeChunk(result, type, data);
        }
        if (!header || !imageData || !end) throw new IOException("invalid PNG cover structure");
        return result.toByteArray();
    }

    static byte[] readPrivateChunk(byte[] png) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(png));
        if (!Arrays.equals(in.readNBytes(8), SIGNATURE)) throw new IOException("invalid PNG signature");
        byte[] privateData = null;
        boolean header = false, end = false;
        while (in.available() > 0) {
            int length = in.readInt();
            if (length < 0 || length > ContainerFormat.MAX_CONTAINER_SIZE) throw new IOException("invalid PNG chunk length");
            byte[] type = in.readNBytes(4), data = in.readNBytes(length);
            if (type.length != 4 || data.length != length) throw new EOFException("truncated PNG chunk");
            int crc = in.readInt(); CRC32 checksum = new CRC32(); checksum.update(type); checksum.update(data);
            if ((int) checksum.getValue() != crc) throw new IOException("PNG chunk CRC mismatch");
            String name = new String(type, StandardCharsets.US_ASCII);
            if (name.equals("IHDR")) header = data.length == 13;
            if (Arrays.equals(type, PRIVATE_TYPE)) {
                if (privateData != null) throw new IOException("duplicate protected PNG chunk");
                privateData = data;
            }
            if (name.equals("IEND")) { end = true; break; }
        }
        if (!header || !end || in.available() != 0 || privateData == null) throw new IOException("invalid protected PNG structure");
        return privateData;
    }

    private static void writeChunk(OutputStream target, byte[] type, byte[] data) throws IOException {
        DataOutputStream out = new DataOutputStream(target);
        out.writeInt(data.length); out.write(type); out.write(data);
        CRC32 crc = new CRC32(); crc.update(type); crc.update(data); out.writeInt((int) crc.getValue());
    }

    private record Location(int type, String path, int offset, int length) {}
}
