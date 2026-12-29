import miku.united_as_one.core.protection.NativeClassDecryptor;
import miku.united_as_one.core.protection.ProtectionProtocol;
import miku.united_as_one.core.protection.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Standalone subprocess test; never puts a release key on a command line. */
public final class ProtectionNativeProbe {
    public static void main(String[] args) throws Exception {
        System.load(Path.of(args[0]).toAbsolutePath().toString());
        if (NativeClassDecryptor.protocolVersion() != ProtectionProtocol.VERSION) throw new AssertionError("protocol");
        if (!NativeClassDecryptor.buildId().equals(args[2])) throw new AssertionError("build identity");
        byte[] payload = Files.readAllBytes(Path.of(args[1]));
        Path work = Path.of(args[1]).getParent();
        ProtectedClassIndex index;
        try (InputStream source = Files.newInputStream(work.resolve("classes.idx"))) {
            index = ProtectedClassIndex.load(source, path -> Files.newInputStream(work.resolve(path)));
            if (!index.internalNames().equals(Set.of("sample/测试𠮷"))
                    || !index.dottedNames().equals(Set.of("sample.测试𠮷"))
                    || !Arrays.equals(index.encryptedRecord("sample/测试𠮷"), payload))
                throw new AssertionError("build/runtime parser contract differs");
        }
        byte[] texture = Files.readAllBytes(work.resolve("texture.bin"));
        String texturePath = "assets/genius_genesis/textures/test.png";
        if (!Arrays.equals(ProtectedTextureRecord.decrypt(texture, texturePath), new byte[]{9,8,7}))
            throw new AssertionError("Native texture round trip");
        texture[texture.length - 1] ^= 1;
        try {
            ProtectedTextureRecord.decrypt(texture, texturePath);
            throw new AssertionError("texture tampering accepted");
        } catch (SecurityException expected) {}
        byte[] zeroHash = new byte[32];
        var windows = new ProtectionBootstrapDescriptor.NativeEntry(1, 1,
                "miku/united_as_one/genesis/api/spell/eldritch/genesis_bootstrap.dll", zeroHash);
        var descriptor = new ProtectionBootstrapDescriptor.Descriptor(3, 2, true,
                HexFormat.of().parseHex(args[2]), "genius_genesis", "2.0",
                "data/genius_genesis/aa/01.bin", "data/genius_genesis/bb/02.bin",
                "data/genius_genesis/cc/03.bin", List.of(windows));
        if (!ProtectionManifest.load(descriptor).probe()) throw new AssertionError("probe descriptor rejected");
        String className = "sample/测试𠮷";
        byte[] aad = ProtectionProtocol.classAad(61, index.buildId(), index.containerId(),
                index.classId(className), index.classSalt(className), index.entryIndex(className),
                index.plainSize(className), payload.length - 16, index.metadataHash(className));
        byte[] plain = NativeClassDecryptor.decrypt(aad, payload);
        if (!Arrays.equals(plain, new byte[]{1,2,3,4,5,6,7})) throw new AssertionError("round trip");
        payload[payload.length - 1] ^= 1;
        reject(aad, payload);
        payload[payload.length - 1] ^= 1;
        aad[0] ^= 1;
        reject(aad, payload);
        aad[0] ^= 1;
        payload[15] ^= 1;
        reject(aad, payload);
        reject(aad, new byte[3]);
        System.out.println("java=" + Runtime.version().feature()
                + " JNI_ROUNDTRIP_OK TAMPER_REJECTED AAD_REJECTED LENGTH_REJECTED NATIVE_TEXTURE_OK NATIVE_ONLY_MANIFEST_OK");
    }
    private static void reject(byte[] aad, byte[] payload) {
        try { NativeClassDecryptor.decrypt(aad, payload); }
        catch (SecurityException expected) { return; }
        throw new AssertionError("unauthenticated plaintext accepted");
    }
}
