package miku.united_as_one.genesis.content.item.spell;

import io.redspace.ironsspellbooks.item.weapons.StaffItem;
import io.redspace.ironsspellbooks.item.weapons.StaffTier;
import miku.bai_ze_li.genesis.api.annotation.GenesisTooltipParticles;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

@GenesisTooltipParticles
public class CelestialSourceStaff extends StaffItem {
    public CelestialSourceStaff() {
        super(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1), new StaffTier(0, 0));
    }
}
