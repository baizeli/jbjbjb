package miku.united_as_one.build.protection;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.util.Arrays;

/** RFC 5869 HKDF-SHA256 limited to the 32-byte class key used by GGC v2. */
final class HkdfSha256 {
    private HkdfSha256() {}

    static byte[] derive(byte[] inputKey, byte[] salt, byte[] info) {
        if (inputKey == null || inputKey.length == 0 || salt == null || salt.length == 0 || info == null)
            throw new IllegalArgumentException("invalid HKDF input");
        byte[] prk = null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(salt, "HmacSHA256"));
            prk = mac.doFinal(inputKey);
            mac.init(new SecretKeySpec(prk, "HmacSHA256"));
            mac.update(info);
            return mac.doFinal(new byte[]{1});
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HKDF-SHA256 is unavailable", e);
        } finally {
            if (prk != null) Arrays.fill(prk, (byte) 0);
        }
    }
}
