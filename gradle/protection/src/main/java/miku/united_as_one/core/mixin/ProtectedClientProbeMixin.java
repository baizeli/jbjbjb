package miku.united_as_one.core.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Inert during normal play. An isolated acceptance process can request a graceful exit. */
@Mixin(TitleScreen.class)
public abstract class ProtectedClientProbeMixin {
    @Inject(method = "init", at = @At("RETURN"))
    private void geniusProtection$ready(CallbackInfo callback) throws ClassNotFoundException {
        if (!Boolean.getBoolean("genius.protection.probe")) return;
        Class.forName("miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState");
        System.err.println("GENESIS_PROTECTION client=title_ready");
        if (Boolean.getBoolean("genius.protection.probe.exit")) Minecraft.getInstance().stop();
    }
}
