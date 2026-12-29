package miku.united_as_one.build.protection;

import org.gradle.work.DisableCachingByDefault;

/** Full release policy: business classes, textures, Windows DLL and Linux SO. */
@DisableCachingByDefault(because = "Random per-build Native key")
public abstract class ProtectedJarTask extends ProtectedProbeJarTask {
    public ProtectedJarTask() {
        getRelease().convention(true);
        getProtectAll().convention(true);
        getEncryptTextures().convention(true);
    }
}
