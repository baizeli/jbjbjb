package miku.united_as_one.core.protection;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/** Native-only authenticated decoding. The caller owns the returned plaintext and its lifetime. */
public final class ProtectedTextureDecoder {
    public byte[] decode(InputStream source, String logicalPath) throws IOException {
        byte[] encoded = source.readNBytes(ProtectionProtocol.MAX_CLASS_CIPHERTEXT_SIZE + 1);
        try {
            byte[] record = ProtectedPngChunks.read(encoded).get(ProtectedPngChunks.TEXTURE_DATA);
            if (record == null) throw new IOException("protected texture record is missing");
            return ProtectedTextureRecord.decrypt(record, logicalPath);
        }
        finally { Arrays.fill(encoded, (byte) 0); }
    }
}
