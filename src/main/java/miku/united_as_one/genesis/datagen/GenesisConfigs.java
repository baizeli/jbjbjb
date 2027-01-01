package miku.united_as_one.genesis.datagen;

import dev.xkmc.l2library.serial.config.ConfigDataProvider;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.data.config.GenesisDataConfigs;
import miku.united_as_one.genesis.data.config.GenesisItemOutlineConfig;
import miku.united_as_one.genesis.data.config.GenesisItemShaderConfig;
import miku.united_as_one.genesis.data.equipment.EquipmentStatsConfig;
import miku.united_as_one.genesis.data.equipment.EquipmentStatsDefaults;
import net.minecraft.data.DataGenerator;

final class GenesisConfigs extends ConfigDataProvider {
    GenesisConfigs(DataGenerator generator) {
        super(generator, Genesis.MOD_ID + " equipment and item configs");
    }

    @Override
    public void add(Collector map) {
        EquipmentStatsDefaults.all().forEach((id, stats) ->
                map.add(GenesisDataConfigs.EQUIPMENT_STATS, id, EquipmentStatsConfig.fromStats(stats)));

        shader(map, "violet_galaxy_ingot", 0, 0.6F, 0.0F, 0.02F, 0.03F, 1.0F);
        shader(map, "laevatain", 15, 0.6F, 0.1F, 0.1F, 0.1F, 1.0F);
        var scroll = GenesisDataConfigs.DEFAULT_SCROLL;
        shader(map, GenesisDataConfigs.SCROLL_KEY.getPath(), scroll.useType(), scroll.scale(),
                scroll.red(), scroll.green(), scroll.blue(), scroll.alpha());
        outline(map, "twisted_chaos_ingot", "black_red");
        outline(map, "mithril_sword", "blue_white");
        outline(map, "mithril_pickaxe", "blue_white");
        outline(map, "disk_spell_book", "blue_white");
        outline(map, "celestial_source_ingot", "rainbow");
    }

    private static void shader(Collector map, String id, int useType, float scale, float red, float green, float blue, float alpha) {
        GenesisItemShaderConfig config = new GenesisItemShaderConfig();
        config.use_type = useType;
        config.scale = scale;
        config.red = red;
        config.green = green;
        config.blue = blue;
        config.alpha = alpha;
        map.add(GenesisDataConfigs.ITEM_SHADER_EFFECTS, Genesis.id(id), config);
    }

    private static void outline(Collector map, String id, String effect) {
        GenesisItemOutlineConfig config = new GenesisItemOutlineConfig();
        config.effect = effect;
        map.add(GenesisDataConfigs.ITEM_OUTLINE_EFFECTS, Genesis.id(id), config);
    }
}
