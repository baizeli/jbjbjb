package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.holy;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.spells.holy.WispSpell;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = WispSpell.class, remap = false)
public abstract class WispSpellMixin extends AbstractSpell {
    @Override
    public float getSpellPower(int spellLevel, @Nullable Entity source) {
        float power = super.getSpellPower(spellLevel, source);
        return RuneType.HOLY.equippedBy(source) ? power * 1.5F : power;
    }
}
