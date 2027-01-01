package miku.united_as_one.genesis.content.item.spell;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class LightningSpellBook extends GenesisSpellBook {
    public LightningSpellBook() {
        this(bookProperties());
    }

    public LightningSpellBook(Properties properties) {
        super(10, properties);
    }

    @Override
    protected void appendBookDescription(ItemStack stack, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip." + Genesis.MOD_ID + ".lightning_spell_book.description_1"));
        tooltip.add(Component.translatable("tooltip." + Genesis.MOD_ID + ".lightning_spell_book.description_2"));
    }
}
