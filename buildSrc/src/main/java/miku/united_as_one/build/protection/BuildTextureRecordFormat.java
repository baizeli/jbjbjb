package miku.united_as_one.build.protection;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

/** Binary texture record embedded inside a normal carrier PNG. */
public final class BuildTextureRecordFormat {
    public static final int MAGIC = 0x47475458; // GGTX
    public static final int VERSION = 2;
    private static final int NONCE_SIZE = 12;
    private BuildTextureRecordFormat() {}

    public static byte[] encrypt(String path, byte[] png, byte[] key, byte[] nonce) {
        requireKey(key);
        byte[] name = ContainerFormat.utf8("texture path", path);
        if (nonce == null || nonce.length != NONCE_SIZE) throw new IllegalArgumentException("invalid nonce");
        if (png == null || png.length > ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE - name.length - 42)
            throw new IllegalArgumentException("texture exceeds 64 MiB limit");
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(aad(path));
            byte[] encrypted = cipher.doFinal(png);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(bytes)) {
                out.writeInt(MAGIC); out.writeShort(VERSION); out.writeShort(0);
                out.writeShort(name.length); out.write(name); out.write(nonce);
                out.writeInt(encrypted.length); out.write(encrypted);
            }
            return bytes.toByteArray();
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("cannot encrypt texture", e);
        }
    }

    public static byte[] decrypt(byte[] record, String expectedPath, byte[] key)
            throws GeneralSecurityException, IOException {
        requireKey(key);
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(record))) {
            if (in.readInt() != MAGIC || in.readUnsignedShort() != VERSION || in.readUnsignedShort() != 0)
                throw new IOException("invalid texture record header");
            int size = in.readUnsignedShort();
            byte[] name = in.readNBytes(size);
            if (!new String(name, StandardCharsets.UTF_8).equals(expectedPath))
                throw new SecurityException("texture resource mismatch");
            byte[] nonce = in.readNBytes(NONCE_SIZE);
            int length = in.readInt();
            if (nonce.length != NONCE_SIZE || length < 16 || length > ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE)
                throw new IOException("invalid texture record");
            byte[] encrypted = in.readNBytes(length);
            if (encrypted.length != length || in.read() != -1) throw new IOException("truncated texture record");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(aad(expectedPath));
            return cipher.doFinal(encrypted);
        }
    }

    public static byte[] aad(String path) {
        return ("genius_genesis.texture.v2\0" + path).getBytes(StandardCharsets.UTF_8);
    }

    private static void requireKey(byte[] key) {
        if (key == null || key.length != 32) throw new IllegalArgumentException("AES-256 key required");
    }
}
