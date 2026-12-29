package miku.united_as_one.core.protection;

import java.util.Objects;

/** Maps logical texture paths to encrypted .sb resources in release builds. */
public final class ProtectedTexturePath {
    private ProtectedTexturePath() {}
    public static String encrypted(String logicalPath) {
        Objects.requireNonNull(logicalPath, "logicalPath");
        String normalized = logicalPath.startsWith("/") ? logicalPath.substring(1) : logicalPath;
        if (normalized.endsWith(".png")) normalized = normalized.substring(0, normalized.length() - 4) + ".sb";
        else if (!normalized.endsWith(".sb")) normalized += ".sb";
        return "/assets/genius_genesis/" + normalized;
    }
    public static String development(String logicalPath) {
        Objects.requireNonNull(logicalPath, "logicalPath");
        String normalized = logicalPath.startsWith("/") ? logicalPath.substring(1) : logicalPath;
        return normalized.endsWith(".png") ? "/assets/genius_genesis/" + normalized : "/assets/genius_genesis/" + normalized + ".png";
    }
}
