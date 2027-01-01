package miku.united_as_one.genesis.data.config;

import dev.xkmc.l2library.serial.config.BaseConfig;
import dev.xkmc.l2library.serial.config.ConfigTypeEntry;
import dev.xkmc.l2library.serial.config.PacketHandlerWithConfig;
import miku.bai_ze_li.genesis.api.equipment.EquipmentStatsManager;
import miku.bai_ze_li.genesis.api.render.outline.GenesisItemOutlineRegistry;
import miku.bai_ze_li.genesis.api.render.shader.GenesisItemShaderEffect;
import miku.bai_ze_li.genesis.api.render.shader.GenesisItemShaderRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.data.equipment.EquipmentStatsConfig;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public final class GenesisDataConfigs {
    private static final PacketHandlerWithConfig HANDLER = new PacketHandlerWithConfig(Genesis.rl("config"), 1);
    public static final ConfigTypeEntry<EquipmentStatsConfig> EQUIPMENT_STATS =
            new ConfigTypeEntry<>(HANDLER, "equipment_stats", EquipmentStatsConfig.class);
    public static final ConfigTypeEntry<GenesisItemShaderConfig> ITEM_SHADER_EFFECTS =
            new ConfigTypeEntry<>(HANDLER, "item_shader_effects", GenesisItemShaderConfig.class);
    public static final ConfigTypeEntry<GenesisItemOutlineConfig> ITEM_OUTLINE_EFFECTS =
            new ConfigTypeEntry<>(HANDLER, "item_outline_effects", GenesisItemOutlineConfig.class);

    // This key describes a spell school on an Iron's scroll, not an item registry entry.
    public static final ResourceLocation SCROLL_KEY = Genesis.id("scroll_celestial_source");
    public static final GenesisItemShaderEffect DEFAULT_SCROLL = new GenesisItemShaderEffect(15, .6F, .1F, .1F, .1F, 1);
    private static volatile GenesisItemShaderEffect celestialScroll = DEFAULT_SCROLL;

    private GenesisDataConfigs() {
    }

    public static GenesisItemShaderEffect celestialScroll() {
        return celestialScroll;
    }

    public static void register() {
        HANDLER.addAfterReloadListener(GenesisDataConfigs::reload);
    }

    private static void reload() {
        EquipmentStatsManager.replace(Genesis.MOD_ID, collect(EQUIPMENT_STATS.getAll(), EquipmentStatsConfig::toStats));
        var shaders = collect(ITEM_SHADER_EFFECTS.getAll(), GenesisItemShaderConfig::toEffect);
        celestialScroll = shaders.getOrDefault(SCROLL_KEY, DEFAULT_SCROLL);
        shaders.remove(SCROLL_KEY);
        GenesisItemShaderRegistry.replace(shaders);
        GenesisItemOutlineRegistry.replace(collect(ITEM_OUTLINE_EFFECTS.getAll(), GenesisItemOutlineConfig::toEffect));
    }

    private static <T extends BaseConfig, V> Map<ResourceLocation, V> collect(Collection<T> configs, Function<T, V> read) {
        Map<ResourceLocation, V> loaded = new LinkedHashMap<>();
        for (var config : configs) {
            var id = config.getID();
            if (id == null) continue;
            try {
                var value = read.apply(config);
                if (value != null) loaded.put(id, value);
                else Genesis.LOGGER.warn("Ignoring unknown {} value for {}", config.getClass().getSimpleName(), id);
            } catch (RuntimeException invalid) {
                Genesis.LOGGER.warn("Skipping invalid {} for {}", config.getClass().getSimpleName(), id, invalid);
            }
        }
        return loaded;
    }
}
