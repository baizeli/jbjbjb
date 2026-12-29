package miku.bai_ze_li.genesis.api.render.effect;

import java.util.List;
import miku.bai_ze_li.genesis.GenesisLib;
import net.minecraft.resources.ResourceLocation;

public final class MeleeTrailResources {
    public static final ResourceLocation TRAIL_9 = texture("mithril_trail_9.png");
    public static final ResourceLocation TRAIL_6 = texture("mithril_trail_6.png");
    public static final ResourceLocation COLOR_1 = texture("mithril_color1.png");
    public static final ResourceLocation COLOR_7 = texture("mithril_color7.png");
    public static final ResourceLocation WHITE = texture("mithril_white.png");
    public static final ResourceLocation COLOR_MAP4 = texture("mithril_color_map4.png");
    public static final ResourceLocation MAP_2 = texture("mithril_map_2.png");

    public static final MeleeTrailTextures DEFAULT_TEXTURES =
            new MeleeTrailTextures(TRAIL_9, COLOR_1, TRAIL_9, WHITE, COLOR_MAP4, COLOR_MAP4, MAP_2);
    public static final MeleeTrailTextures OVERLORD_TEXTURES =
            new MeleeTrailTextures(TRAIL_9, COLOR_7, TRAIL_9, WHITE, COLOR_MAP4, COLOR_MAP4, MAP_2);
    public static final MeleeTrailTextures OVERLORD_POWER_TEXTURES = OVERLORD_TEXTURES.withWarp(TRAIL_6);

    public static final MeleeTrailStage OVERLORD_STAGE_A =
            new MeleeTrailStage(0.0F, 215.0F, 3, 0.0F, 90.0F, 75.0F, 1.0F, 1, 0, 0);
    public static final MeleeTrailStage OVERLORD_STAGE_B =
            new MeleeTrailStage(90.0F, 300.0F, 3, 0.0F, 90.0F, -40.0F, 1.0F, 1, 0, 0);
    public static final MeleeTrailStage OVERLORD_STAGE_C_PRIMARY =
            new MeleeTrailStage(250.0F, 0.0F, 2, -45.0F, 90.0F, 75.0F, 1.5F, 1, 1, 1);
    public static final MeleeTrailStage OVERLORD_STAGE_C_SECONDARY =
            new MeleeTrailStage(0.0F, 230.0F, 4, -45.0F, 90.0F, 90.0F, 1.2F, 1, 0, 2);

    public static final List<MeleeTrailStage> OVERLORD_COMBO = List.of(
            OVERLORD_STAGE_A,
            OVERLORD_STAGE_B,
            OVERLORD_STAGE_A,
            OVERLORD_STAGE_B,
            OVERLORD_STAGE_C_PRIMARY,
            OVERLORD_STAGE_C_SECONDARY
    );

    private MeleeTrailResources() {
    }

    public static ResourceLocation texture(String fileName) {
        return new ResourceLocation(GenesisLib.MODID, "textures/images/" + fileName);
    }
}
