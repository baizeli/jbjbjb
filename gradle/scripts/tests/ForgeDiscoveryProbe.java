import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.ModDirTransformerDiscoverer;
import net.minecraftforge.fml.loading.moddiscovery.ModsFolderLocator;
import java.nio.file.*;
import java.util.*;

/** Checks the user-provided found-list repair against Forge's real discovery code. */
public final class ForgeDiscoveryProbe {
    public static void main(String[] args) throws Exception {
        Path input = Path.of(args[0]).toAbsolutePath();
        Path parent = Path.of(args[1]).toAbsolutePath();
        Files.createDirectories(parent);
        Path game = Files.createTempDirectory(parent, "discovery-");
        Path mods = Files.createDirectory(game.resolve("mods"));
        Path jar = Files.copy(input, mods.resolve(input.getFileName()));
        FMLPaths.loadAbsolutePaths(game);
        var services = new ModDirTransformerDiscoverer().candidates(game);
        boolean serviceFound = services.stream().flatMap(p -> Arrays.stream(p.paths())).anyMatch(jar::equals);
        boolean excludedBefore = ModDirTransformerDiscoverer.allExcluded().contains(jar);
        try (var loader = new java.net.URLClassLoader(new java.net.URL[]{jar.toUri().toURL()},
                ForgeDiscoveryProbe.class.getClassLoader())) {
            Class.forName("miku.united_as_one.core.protection.ServiceModCompatibility", true, loader)
                    .getMethod("allowModDiscovery").invoke(null);
        }
        boolean ordinaryMod;
        try (var candidates = new ModsFolderLocator().scanCandidates()) {
            ordinaryMod = candidates.anyMatch(jar::equals);
        }
        String report = "forgeVersion=47.4.0\nserviceDiscovered=" + serviceFound
                + "\nexcludedBeforeRepair=" + excludedBefore + "\nordinaryModAfterRepair=" + ordinaryMod + "\n";
        Files.writeString(parent.resolve("forge-discovery.properties"), report);
        System.out.print(report);
        if (!serviceFound || !ordinaryMod)
            throw new IllegalStateException("Forge service/mod discovery repair failed");
    }
}

