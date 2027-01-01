package miku.united_as_one.genesis.architecture;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class PackageLayoutTest {
    private static final String MAIN = "miku.united_as_one.genesis";
    private static final String LIB = "miku.bai_ze_li.genesis";
    private static final Path SOURCE = Path.of("src/main");
    private static final Path LIB_SOURCE = Path.of("src-lib/main");

    @Test
    void mixinManifestsListEverySourceOnceAndOnlyOnTheRightSide() throws IOException {
        verifyMixins(SOURCE, MAIN + ".mixin", List.of("genius_genesis.mixins.json"));
        verifyMixins(LIB_SOURCE, LIB + ".internal.mixin", List.of("genesis_api.core.mixins.json", "genesis_api.mixins.json"));
    }

    private static void verifyMixins(Path root, String prefix, List<String> manifests) throws IOException {
        var declared = new HashSet<String>();
        for (String file : manifests) {
            var config = JsonParser.parseString(Files.readString(root.resolve("resources").resolve(file))).getAsJsonObject();
            assertTrue(config.get("required").getAsBoolean(), file);
            assertEquals(1, config.getAsJsonObject("injectors").get("defaultRequire").getAsInt(), file);
            for (String side : List.of("mixins", "client", "server")) {
                if (!config.has(side)) continue;
                for (var item : config.getAsJsonArray(side)) {
                    String name = config.get("package").getAsString() + "." + item.getAsString();
                    assertTrue(declared.add(name), "Duplicate mixin " + name);
                    assertEquals("client".equals(side), name.startsWith(prefix + ".client."), name);
                }
            }
        }
        var classes = new HashSet<String>();
        Path base = root.resolve("java");
        for (Path file : javaFiles(base.resolve(prefix.replace('.', '/')))) {
            assertTrue(Files.readString(file).contains("@Mixin("), file.toString());
            classes.add(binaryName(base, file));
        }
        assertEquals(classes, declared);
    }

    @Test
    void packagesMatchDirectoriesAndKeepRenderingOffTheServer() throws IOException {
        verifyPackages(SOURCE, MAIN, "Genesis", Set.of("client", "combat", "commands", "compat", "content",
                "data", "datagen", "gametest", "mixin", "network"));
        verifyPackages(LIB_SOURCE, LIB, "GenesisLib", Set.of("api", "internal"));
    }

    private static void verifyPackages(Path root, String base, String entry, Set<String> domains) throws IOException {
        var java = root.resolve("java");
        for (Path file : javaFiles(java.resolve(base.replace('.', '/')))) {
            String text = Files.readString(file);
            String name = binaryName(java, file);
            assertTrue(text.contains("package " + name.substring(0, name.lastIndexOf('.')) + ";"), name);
            String relative = name.substring(base.length() + 1);
            int dot = relative.indexOf('.');
            if (dot < 0) assertEquals(entry, relative);
            else assertTrue(domains.contains(relative.substring(0, dot)), name);
            if (base.equals(LIB)) {
                assertFalse(text.contains(MAIN + ".") || text.contains("top.theillusivec4.curios.")
                        || text.contains("dev.xkmc.") || text.contains("io.redspace.ironsspellbooks."), name);
            }
            if (relative.startsWith("client.") || relative.startsWith("datagen.") || relative.startsWith("api.render.")
                    || relative.contains("mixin.client.")) continue;
            assertFalse(text.contains("net.minecraft.client.") || text.contains("com.mojang.blaze3d."), name);
            if (text.contains(MAIN + ".client.")) {
                assertTrue(text.contains("@OnlyIn(Dist.CLIENT)") || text.contains("DistExecutor.unsafeRunWhenOn(Dist.CLIENT")
                        || text.contains("FMLEnvironment.dist == Dist.CLIENT"), "Unguarded client linkage in " + name);
            }
        }
    }

    @Test
    void forgeCanDiscoverEveryGameTest() throws IOException {
        Path java = SOURCE.resolve("java");
        var tests = new HashSet<String>();
        var method = Pattern.compile("@GameTest\\([^)]*\\)\\s+public static void (\\w+)\\(");
        for (Path file : javaFiles(java)) {
            var text = Files.readString(file);
            if (!text.contains("@GameTest(")) continue;
            String name = binaryName(java, file);
            assertTrue(name.startsWith(MAIN + ".gametest."), name);
            assertTrue(text.contains("@GameTestHolder(Genesis.MOD_ID)"), name);
            assertTrue(text.contains("@PrefixGameTestTemplate(false)"), name);
            int count = 0;
            var found = method.matcher(text);
            while (found.find()) {
                assertTrue(tests.add(file.getFileName() + "#" + found.group(1)), name);
                count++;
            }
            assertEquals(text.lines().filter(line -> line.contains("@GameTest(")).count(), count, name);
        }
        assertTrue(tests.size() >= 52, "GameTests found " + tests.size());
        assertTrue(Files.isRegularFile(SOURCE.resolve("resources/data/genius_genesis/structures/empty.nbt")));
    }

    private static List<Path> javaFiles(Path directory) throws IOException {
        try (var paths = Files.walk(directory)) {
            return paths.filter(path -> path.toString().endsWith(".java")).toList();
        }
    }

    private static String binaryName(Path base, Path file) {
        String name = base.relativize(file).toString().replace('\\', '.').replace('/', '.');
        return name.substring(0, name.length() - ".java".length());
    }
}
