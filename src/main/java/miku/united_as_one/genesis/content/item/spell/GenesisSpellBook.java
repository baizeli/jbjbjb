package miku.united_as_one.genesis.content.item.spell;

import io.redspace.ironsspellbooks.api.item.curios.AffinityData;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.util.TooltipsUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public abstract class GenesisSpellBook extends SpellBook {
    protected GenesisSpellBook(int slots, Properties properties) {
        super(slots, properties);
    }

    // Match the equipment defaults used by the original one-argument SpellBook constructor.
    public static Properties bookProperties() {
        return new Properties().stacksTo(1).rarity(Rarity.UNCOMMON);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level,
                                @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        appendBookDescription(stack, tooltip);
    }

    protected void appendBookDescription(ItemStack stack, List<Component> tooltip) {
        AffinityData affinityData = AffinityData.getAffinityData(stack);
        if (affinityData.affinityData().isEmpty()) {
            return;
        }
        int index = TooltipsUtils.indexOfComponent(tooltip, "tooltip.irons_spellbooks.spellbook_spell_count");
        tooltip.addAll(index < 0 ? tooltip.size() : index + 1, affinityData.getDescriptionComponent());
    }
}
