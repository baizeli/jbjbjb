package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ProtectedManifestSignerTest {
    @Test void signsCanonicalInventoryAndRejectsTampering() throws Exception {
        KeyPair pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        Path key = Files.createTempFile("genesis-signing-", ".pk8");
        try {
            Files.write(key, pair.getPrivate().getEncoded());
            Map<String, byte[]> payloads = new LinkedHashMap<>();
            payloads.put("z/file.bin", new byte[]{3});
            payloads.put("a/file.bin", new byte[]{1, 2});
            var signed = ProtectedManifestSigner.sign(payloads,
                    "00112233445566778899aabbccddeeff", "pure-java-protected", key);
            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(
                    new X509EncodedKeySpec(pair.getPublic().getEncoded())));
            verifier.update(signed.manifest());
            assertTrue(verifier.verify(signed.signature()));
            byte[] tampered = signed.manifest(); tampered[tampered.length - 1] ^= 1;
            verifier.initVerify(pair.getPublic()); verifier.update(tampered);
            assertFalse(verifier.verify(signed.signature()));
            assertTrue(new String(signed.manifest(), java.nio.charset.StandardCharsets.ISO_8859_1)
                    .indexOf("a/file.bin") < new String(signed.manifest(), java.nio.charset.StandardCharsets.ISO_8859_1)
                    .indexOf("z/file.bin"));
        } finally { Files.deleteIfExists(key); }
    }
}
