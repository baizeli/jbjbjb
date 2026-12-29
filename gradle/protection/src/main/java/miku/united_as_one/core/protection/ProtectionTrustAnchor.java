package miku.united_as_one.core.protection;

import java.util.Base64;

/** Public Ed25519 trust anchor. The matching private key is kept outside the repository. */
public final class ProtectionTrustAnchor {
    private static final byte[] ED25519_X509 = Base64.getDecoder().decode(
            "MCowBQYDK2VwAyEAIrrqyrKmgrWfPXze0H6pY/ffjJPSkwcgwopj3n7BJRs=");
    private ProtectionTrustAnchor() {}
    public static byte[] publicKey() { return ED25519_X509.clone(); }
}
