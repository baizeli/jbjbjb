package miku.bai_ze_li.genesis.api.render.effect.slash;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class SlashEffectManager {
    private static final int MAX_SLASH_EFFECTS = 256;
    private static final List<SlashEffect> EFFECTS = new ArrayList<>();

    public static void add(SlashEffect effect) {
        while (EFFECTS.size() >= MAX_SLASH_EFFECTS) {
            EFFECTS.remove(0);
        }
        EFFECTS.add(effect);
    }

    public static void tick() {
        Iterator<SlashEffect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            SlashEffect effect = it.next();
            effect.tick();
            if (effect.isFinished()) {
                it.remove();
            }
        }
    }

    public static void render(PoseStack poseStack, MultiBufferSource buffer, float partialTick) {
        for (SlashEffect effect : EFFECTS) {
            effect.render(poseStack, buffer, partialTick);
        }
    }

    public static void clear() {
        EFFECTS.clear();
    }
}
