package miku.united_as_one.genesis.client.render.entity.meteor;

import miku.bai_ze_li.genesis.api.render.TrailHelp;
import net.minecraft.util.Mth;

import java.util.List;

final class MeteorColors {
    private static final List<Integer> RAINBOW = List.of(
            0xFF0000, 0xFF7F00, 0xFFFF00, 0x7FFF00, 0x00FF00, 0x00FF7F, 0x00FFFF,
            0x007FFF, 0x0000FF, 0x3F00FF, 0x7F00FF, 0xFF00FF, 0xFF007F, 0xFF0000);

    private MeteorColors() {
    }

    static float wrap(float value) {
        return value - Mth.floor(value);
    }

    static void sample(float gradient, float pulse, float[] rgb) {
        TrailHelp.interpolateGradientColor(gradient, RAINBOW, rgb);
        for (int i = 0; i < 3; i++) rgb[i] = Mth.clamp(rgb[i] * pulse, 0.0F, 1.0F);
    }
}
