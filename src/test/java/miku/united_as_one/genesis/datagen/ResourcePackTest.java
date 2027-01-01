package miku.united_as_one.genesis.datagen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class ResourcePackTest {
    private static final Path MANUAL = Path.of("src/main/resources/assets/genius_genesis");
    private static final Path GENERATED = Path.of("src/generated/resources/assets/genius_genesis");

    @Test
    void translationsCoverGeneratedLabelsAndSoundDefinitions() throws IOException {
        var en = json(MANUAL.resolve("lang/en_us.json"));
        var zh = json(MANUAL.resolve("lang/zh_cn.json"));
        assertEquals(en.keySet(), zh.keySet());
        for (var label : json(GENERATED.resolve("lang/en_us.json")).keySet()) {
            assertTrue(en.has(label), label);
        }
        var sounds = json(MANUAL.resolve("sounds.json"));
        assertEquals(8, sounds.size());
        for (var definition : sounds.entrySet()) {
            var sound = definition.getValue().getAsJsonObject();
            if (sound.has("subtitle")) {
                String key = sound.get("subtitle").getAsString();
                assertTrue(en.has(key), key);
            }
            for (var entry : sound.getAsJsonArray("sounds")) {
                String id = (entry.isJsonObject() ? entry.getAsJsonObject().get("name") : entry).getAsString();
                reference("sounds/", id, ".ogg", definition.getKey());
            }
        }
        for (var sprite : json(MANUAL.resolve("particles/overlord_particle.json")).getAsJsonArray("textures")) {
            reference("textures/particle/", sprite.getAsString(), ".png", "overlord_particle");
        }
    }

    @Test
    void blockStatesModelsOverridesAndTexturesResolveWithoutShadowing() throws IOException {
        for (Path folder : List.of(GENERATED.resolve("blockstates"), GENERATED.resolve("models"), MANUAL.resolve("models"))) {
            try (var entries = Files.walk(folder)) {
                for (Path file : entries.filter(p -> p.toString().endsWith(".json")).toList()) {
                    if (file.startsWith(GENERATED)) {
                        assertFalse(Files.exists(MANUAL.resolve(GENERATED.relativize(file))), () -> "Shadowed " + file);
                    }
                    inspect(json(file), file.toString());
                }
            }
        }
    }

    @Test
    void shaderInputsMatchBothStagesAndAreUsed() throws IOException {
        Path shaders = Path.of("src-lib/main/resources/assets/genesis_api/shaders/core");
        var uniform = Pattern.compile("\\buniform\\s+\\w+\\s+(\\w+)[^;]*;");
        try (var entries = Files.list(shaders)) {
            var programs = entries.filter(p -> p.toString().endsWith(".json")).toList();
            assertFalse(programs.isEmpty());
            for (Path file : programs) {
                var config = json(file);
                var inputs = new HashSet<String>();
                for (String field : List.of("samplers", "uniforms")) {
                    if (!config.has(field)) continue;
                    for (var input : config.getAsJsonArray(field)) {
                        String name = input.getAsJsonObject().get("name").getAsString();
                        assertTrue(inputs.add(name), () -> file + " duplicates " + name);
                    }
                }

                String source = shaderStage(shaders, config, "vertex", ".vsh") + "\n"
                        + shaderStage(shaders, config, "fragment", ".fsh");
                source = source.replaceAll("(?s)/\\*.*?\\*/|//[^\\n]*", "");
                var declarations = uniform.matcher(source);
                var names = new HashSet<String>();
                while (declarations.find()) names.add(declarations.group(1));
                assertEquals(inputs, names, file.toString());
                String body = declarations.replaceAll("");
                for (String name : names) {
                    assertTrue(Pattern.compile("\\b" + Pattern.quote(name) + "\\b").matcher(body).find(),
                            () -> file + " has unused shader input " + name);
                }
            }
        }
    }

    private static String shaderStage(Path root, JsonObject config, String stage, String extension) throws IOException {
        String id = config.get(stage).getAsString();
        assertTrue(id.startsWith("genesis_api:"), id);
        return Files.readString(root.resolve(id.substring("genesis_api:".length()) + extension));
    }

    private static JsonObject json(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static void inspect(JsonElement element, String source) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(child -> inspect(child, source));
        } else if (element.isJsonObject()) {
            for (var entry : element.getAsJsonObject().entrySet()) {
                JsonElement value = entry.getValue();
                switch (entry.getKey()) {
                    case "model", "parent" -> {
                        if (value.isJsonPrimitive()) reference("models/", value.getAsString(), ".json", source);
                    }
                    case "textures" -> value.getAsJsonObject().entrySet().forEach(texture ->
                            reference("textures/", texture.getValue().getAsString(), ".png", source));
                    case "mask" -> {
                        if (value.isJsonPrimitive()) reference("textures/", value.getAsString(), ".png", source);
                    }
                    default -> inspect(value, source);
                }
            }
        }
    }

    private static void reference(String prefix, String id, String extension, String source) {
        if (!id.startsWith("genius_genesis:")) return;
        String relative = prefix + id.substring("genius_genesis:".length()) + extension;
        assertTrue(Files.isRegularFile(MANUAL.resolve(relative)) || Files.isRegularFile(GENERATED.resolve(relative)),
                () -> source + " refers to missing " + relative);
    }
}
