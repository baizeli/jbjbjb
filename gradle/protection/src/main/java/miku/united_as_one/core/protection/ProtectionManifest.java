package miku.united_as_one.core.protection;

import java.io.IOException;
import java.util.HexFormat;

/** Validated runtime view of the binary bootstrap descriptor. */
public record ProtectionManifest(String modId, String modVersion, String buildId, String edition,
                                 String classIndexPath, String inventoryPath, String signaturePath,
                                 String windowsPath, String windowsSha256,
                                 String corePath, String coreSha256, boolean probe) {
    public static ProtectionManifest load(ProtectionBootstrapDescriptor.Descriptor source) throws IOException {
        if (source == null || source.protocol() != ProtectionProtocol.RESOURCE_LAYOUT_VERSION)
            throw new IOException("protected resource protocol mismatch");
        String windowsPath = "", windowsHash = "", corePath = "", coreHash = "";
        for (ProtectionBootstrapDescriptor.NativeEntry entry : source.natives()) {
            String hash = HexFormat.of().formatHex(entry.sha256());
            if (entry.kind() == 1 && entry.platform() == 1) { windowsPath = entry.path(); windowsHash = hash; }
            else if (entry.kind() == 1 && entry.platform() == 2) throw new IOException("Linux SO is not supported");
            else if (entry.kind() == 2 && entry.platform() == 1) { corePath = entry.path(); coreHash = hash; }
            else throw new IOException("unsupported Native descriptor entry");
        }
        String edition = switch (source.edition()) {
            case 1 -> "native-protected";
            case 2 -> "pure-java-protected";
            default -> throw new IOException("invalid protected edition");
        };
        if (windowsPath.isEmpty()) throw new IOException("Windows protection DLL is missing");
        if (source.edition() == 1 && corePath.isEmpty()) throw new IOException("Native UI edition is missing genesis_core.dll");
        if (source.edition() == 2 && !corePath.isEmpty()) throw new IOException("pure Java UI edition contains genesis_core.dll");
        return new ProtectionManifest(source.modId(), source.modVersion(), HexFormat.of().formatHex(source.buildId()),
                edition, source.classIndex(), source.inventory(), source.signature(), windowsPath, windowsHash,
                corePath, coreHash, source.probe());
    }

    public boolean nativeUi() { return edition.equals("native-protected"); }

    public String nativeSha256(ProtectionPlatform platform) {
        String hash = windowsSha256;
        if (hash.isEmpty()) throw new ProtectionException("protected build does not support this platform");
        return hash;
    }

    public String nativePath(ProtectionPlatform platform) {
        String path = windowsPath;
        if (path.isEmpty()) throw new ProtectionException("protected build does not support this platform");
        return path;
    }
}
