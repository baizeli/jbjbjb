package miku.united_as_one.build.protection;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Set;

/** Per-build non-secret resource names for signed protection metadata. */
public record RandomResourceLayout(String classIndex, String inventory, String signature) {
    public RandomResourceLayout {
        if (Set.of(classIndex, inventory, signature).size() != 3)
            throw new IllegalArgumentException("protected metadata paths must be distinct");
    }

    public static RandomResourceLayout create(String modId, SecureRandom random) {
        if (modId == null || !modId.matches("[a-z0-9_.-]+")) throw new IllegalArgumentException("invalid mod ID");
        Objects.requireNonNull(random, "random");
        return new RandomResourceLayout(path(modId, random), path(modId, random), path(modId, random));
    }

    private static String path(String modId, SecureRandom random) {
        byte[] directory = new byte[16], file = new byte[12];
        random.nextBytes(directory); random.nextBytes(file);
        return "data/" + modId + "/" + HexFormat.of().formatHex(directory) + "/"
                + HexFormat.of().formatHex(file) + ".bin";
    }
}
