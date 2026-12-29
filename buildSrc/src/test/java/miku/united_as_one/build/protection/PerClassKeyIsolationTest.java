package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;

import java.util.HexFormat;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import static org.junit.jupiter.api.Assertions.*;

class PerClassKeyIsolationTest {
    private static final HexFormat HEX = HexFormat.of();

    @Test void matchesRfc5869Sha256CaseOne() {
        byte[] ikm = HEX.parseHex("0b".repeat(22));
        byte[] salt = HEX.parseHex("000102030405060708090a0b0c");
        byte[] info = HEX.parseHex("f0f1f2f3f4f5f6f7f8f9");
        assertEquals("3cb25f25faacd57a90434f64d0362f2a"
                        + "2d2d0a90cf1a5a4c5db02d56ecc4c5bf",
                HEX.formatHex(HkdfSha256.derive(ikm, salt, info)));
    }

    @Test void classBuildContainerSaltAndIndexAllIsolateKeys() throws Exception {
        byte[] secret = new byte[32];
        byte[] buildA = HEX.parseHex("00112233445566778899aabbccddeeff");
        byte[] buildB = buildA.clone(); buildB[0] ^= 1;
        byte[] containerA = HEX.parseHex("102132435465768798a9bacbdcedfe0f");
        byte[] containerB = containerA.clone(); containerB[0] ^= 1;
        byte[] classA = HEX.parseHex("ffeeddccbbaa99887766554433221100");
        byte[] classB = classA.clone(); classB[0] ^= 1;
        byte[] saltA = new byte[32]; saltA[0] = 1;
        byte[] saltB = saltA.clone(); saltB[0] ^= 2;

        byte[] baseline = derive(secret, saltA, buildA, containerA, classA, 0);
        byte[] otherClass = derive(secret, saltA, buildA, containerA, classB, 0);
        assertFalse(java.util.Arrays.equals(baseline, otherClass));
        assertFalse(java.util.Arrays.equals(baseline, derive(secret, saltA, buildB, containerA, classA, 0)));
        assertFalse(java.util.Arrays.equals(baseline, derive(secret, saltA, buildA, containerB, classA, 0)));
        assertFalse(java.util.Arrays.equals(baseline, derive(secret, saltB, buildA, containerA, classA, 0)));
        assertFalse(java.util.Arrays.equals(baseline, derive(secret, saltA, buildA, containerA, classA, 1)));

        byte[] nonce = new byte[12];
        Cipher encrypt = Cipher.getInstance("AES/GCM/NoPadding");
        encrypt.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(baseline, "AES"), new GCMParameterSpec(128, nonce));
        byte[] ciphertext = encrypt.doFinal(new byte[]{1, 2, 3});
        Cipher decrypt = Cipher.getInstance("AES/GCM/NoPadding");
        decrypt.init(Cipher.DECRYPT_MODE, new SecretKeySpec(otherClass, "AES"), new GCMParameterSpec(128, nonce));
        assertThrows(AEADBadTagException.class, () -> decrypt.doFinal(ciphertext));
    }

    private byte[] derive(byte[] secret, byte[] salt, byte[] build, byte[] container,
                          byte[] classId, int index) {
        return HkdfSha256.derive(secret, salt,
                ContainerFormat.classKeyInfo(build, container, classId, index));
    }
}
