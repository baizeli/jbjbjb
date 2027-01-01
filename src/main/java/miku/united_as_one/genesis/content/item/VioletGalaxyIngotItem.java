package miku.united_as_one.genesis.content.item;

import miku.bai_ze_li.genesis.api.annotation.GenesisTooltipBackground;
import miku.bai_ze_li.genesis.api.annotation.GenesisTooltipParticles;
import miku.bai_ze_li.genesis.api.render.tooltip.background.GenesisTooltipBackgroundPreset;
import net.minecraft.world.item.Item;

@GenesisTooltipBackground(preset = GenesisTooltipBackgroundPreset.PURPLE_GLASS)
@GenesisTooltipParticles(preset = GenesisTooltipParticles.Preset.PURPLE)
public final class VioletGalaxyIngotItem extends Item {
    public VioletGalaxyIngotItem(Properties properties) {
        super(properties);
    }
}
