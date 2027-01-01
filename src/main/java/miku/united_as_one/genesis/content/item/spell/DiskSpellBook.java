package miku.united_as_one.genesis.content.item.spell;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class DiskSpellBook extends GenesisSpellBook {
    public DiskSpellBook() {
        this(bookProperties());
    }

    public DiskSpellBook(Properties properties) {
        super(13, properties);
    }

    @Override
    protected void appendBookDescription(ItemStack stack, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip." + Genesis.MOD_ID + ".disk_spell_book.description"));
    }
}
