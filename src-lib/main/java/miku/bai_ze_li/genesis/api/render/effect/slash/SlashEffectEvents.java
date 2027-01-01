package miku.bai_ze_li.genesis.api.render.effect.slash;

import miku.bai_ze_li.genesis.GenesisLib;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GenesisLib.MODID, value = Dist.CLIENT)
public final class SlashEffectEvents {
    private SlashEffectEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            SlashEffectManager.tick();
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }

        if (SlashEffectManager.isEmpty() || GenesisShaderCompat.hasDeferredWorldPass()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        SlashEffectManager.render(event.getPoseStack(), bufferSource, event.getPartialTick());
        bufferSource.endBatch();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            SlashEffectManager.clear();
        }
    }
}
