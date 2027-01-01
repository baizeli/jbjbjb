package miku.united_as_one.genesis.content.item;

import miku.bai_ze_li.genesis.api.annotation.GenesisTooltipParticles;
import net.minecraft.world.item.Item;

@GenesisTooltipParticles(preset = GenesisTooltipParticles.Preset.GOLD)
public final class DivineMetalIngotItem extends Item {
    public DivineMetalIngotItem(Properties properties) {
        super(properties);
    }
}
