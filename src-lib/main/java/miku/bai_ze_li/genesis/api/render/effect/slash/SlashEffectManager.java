package miku.bai_ze_li.genesis.api.render.effect.slash;

import com.mojang.blaze3d.vertex.PoseStack;
import miku.bai_ze_li.genesis.api.render.shader.GenesisRenderType;
import net.minecraft.client.renderer.MultiBufferSource;

import java.util.ArrayDeque;
import java.util.Deque;

public class SlashEffectManager {
    private static final int MAX_SLASH_EFFECTS = 256;
    private static final Deque<SlashEffect> EFFECTS = new ArrayDeque<>(MAX_SLASH_EFFECTS);

    public static void add(SlashEffect effect) {
        if (EFFECTS.size() >= MAX_SLASH_EFFECTS) {
            EFFECTS.removeFirst();
        }
        EFFECTS.addLast(effect);
    }

    public static void tick() {
        EFFECTS.removeIf(effect -> {
            effect.tick();
            return effect.isFinished();
        });
    }

    public static boolean isEmpty() {
        return EFFECTS.isEmpty();
    }

    public static void render(PoseStack poseStack, MultiBufferSource buffer, float partialTick) {
        SlashEffect previous = null;
        for (SlashEffect effect : EFFECTS) {
            // Uniforms are applied at draw time. Flush before a different age or color overwrites them.
            if (previous != null && !effect.sharesUniforms(previous)
                    && buffer instanceof MultiBufferSource.BufferSource source) {
                source.endBatch(GenesisRenderType.ribbon);
            }
            effect.render(poseStack, buffer, partialTick);
            previous = effect;
        }
    }

    public static void clear() {
        EFFECTS.clear();
    }
}
