package miku.united_as_one.genesis.mixin.ironsspellbooks.menu;

import com.llamalad7.mixinextras.sugar.Cancellable;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.block.scroll_forge.ScrollForgeTile;
import io.redspace.ironsspellbooks.gui.scroll_forge.ScrollForgeMenu;
import io.redspace.ironsspellbooks.item.InkItem;
import miku.united_as_one.genesis.content.spell.rarity.InnateRarity;
import miku.united_as_one.genesis.content.spell.rarity.SpellRarityLevelResolver;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ScrollForgeMenu.class, remap = false)
public abstract class ScrollForgeMenuInnateMixin {
    @Shadow @Final public ScrollForgeTile blockEntity;
    @Shadow @Final private Level level;
    @Shadow @Final private Slot inkSlot;
    @Shadow @Final private Slot resultSlot;

    // AbstractContainerMenu owns this vanilla method. Let the AP emit its SRG selector.
    @Inject(method = "stillValid(Lnet/minecraft/world/entity/player/Player;)Z", remap = true,
            at = @At("HEAD"), cancellable = true, require = 1)
    private void genesis$keepMenuValidDuringInnateInkSync(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (inkSlot.getItem().getItem() instanceof InkItem ink
                && InnateRarity.is(ink.getRarity())) {
            var pos = blockEntity.getBlockPos();
            boolean sameBlockEntity = level.getBlockEntity(pos) == blockEntity;
            boolean withinUseDistance = player.distanceToSqr(
                    pos.getX() + 0.5D,
                    pos.getY() + 0.5D,
                    pos.getZ() + 0.5D
            ) <= 64.0D;
            cir.setReturnValue(sameBlockEntity && withinUseDistance);
        }
    }

    @Redirect(
            method = "setupResultSlot",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;getMinLevelForRarity(Lio/redspace/ironsspellbooks/api/spells/SpellRarity;)I"
            )
    )
    private int genesis$useExactInkRarityLevel(AbstractSpell spell, SpellRarity rarity, @Cancellable CallbackInfo ci) {
        int level = SpellRarityLevelResolver.findFirstExactLevel(spell, rarity);
        if (level < 1) {
            if (resultSlot.hasItem()) resultSlot.set(ItemStack.EMPTY);
            ci.cancel();
        }
        return level;
    }
}
