package miku.united_as_one.genesis.mixin.client.ironsspellbooks;

import io.redspace.ironsspellbooks.gui.overlays.SpellWheelOverlay;
import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState;
import miku.united_as_one.genesis.client.spellhud.SpellCardHudClientEvents;
import miku.united_as_one.genesis.client.spellhud.SpellCardHudClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = SpellWheelOverlay.class, remap = false)
public abstract class SpellWheelSelectionMixin {
    @ModifyArg(method = "close()V", at = @At(value = "INVOKE",
            target = "Lio/redspace/ironsspellbooks/api/magic/SpellSelectionManager;makeSelection(I)V"),
            index = 0, require = 1, remap = false)
    private int geniusGenesis$recordWheelSelection(int nextIndex) {
        return SpellCardHudClientEvents.select(SpellCardAnimationState.SelectionSource.WHEEL,
                nextIndex, SpellCardHudClock.nowMillis());
    }
}
