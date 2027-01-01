package miku.united_as_one.genesis.mixin.client.render;

import miku.united_as_one.genesis.client.render.trail.TrailRender;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void genesis$collectTrails(CallbackInfo ci) {
        TrailRender.beginFrame();
    }
}
