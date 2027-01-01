package miku.united_as_one.genesis.mixin.client.ironsspellbooks;

import io.redspace.ironsspellbooks.player.ClientInputEvents;
import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState;
import miku.united_as_one.genesis.client.spellhud.SpellCardHudClientEvents;
import miku.united_as_one.genesis.client.spellhud.SpellCardHudClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = ClientInputEvents.class, remap = false)
public abstract class SpellScrollSelectionMixin {
    @ModifyArg(method = {
            "handleSpellBarScrollModifier(I)Z",
            "clientMouseScrolled(Lnet/minecraftforge/client/event/InputEvent$MouseScrollingEvent;)V"
    }, at = @At(value = "INVOKE",
            target = "Lio/redspace/ironsspellbooks/api/magic/SpellSelectionManager;makeSelection(I)V"),
            index = 0, require = 1, remap = false)
    private static int geniusGenesis$recordScrollSelection(int nextIndex) {
        return SpellCardHudClientEvents.select(SpellCardAnimationState.SelectionSource.SCROLL,
                nextIndex, SpellCardHudClock.nowMillis());
    }
}
