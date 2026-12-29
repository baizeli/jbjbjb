package miku.united_as_one.core.protection;

public final class NativeClassDecryptor {
    private NativeClassDecryptor() {}
    public static native int protocolVersion();
    public static native String buildId();
    public static native byte[] decrypt(byte[] aad, byte[] payload);
}
