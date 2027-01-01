package miku.bai_ze_li.genesis.api.render.shader;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import miku.bai_ze_li.genesis.GenesisLib;
import miku.bai_ze_li.genesis.api.render.cosmic.AvaritiaShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.util.Objects;
import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = GenesisLib.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class GenesisShaders {
    @Nullable
    public static ShaderInstance haloShader;
    @Nullable
    private static ShaderInstance ribbonShader;
    @Nullable
    private static ShaderInstance colorfulShader;
    @Nullable
    private static ShaderInstance floridShader;
    @Nullable
    private static ShaderInstance rainbowShader;
    @Nullable
    private static ShaderInstance heatWaveShader;
    @Nullable
    private static ShaderInstance trailMaskShader;
    @Nullable
    private static ShaderInstance meteorStarShader;
    @Nullable
    private static ShaderInstance meleeTrailShader;
    @Nullable
    public static ShaderInstance genesisOutline;
    @Nullable
    public static ShaderInstance genesisBloomBlur;
    @Nullable
    public static ShaderInstance genesisBloom;
    @Nullable
    private static ShaderInstance guiBackgroundBlur;

    public static ShaderInstance getHaloShader() {
        return Objects.requireNonNull(haloShader, "Halo shader not registered");
    }

    @Nullable
    public static ShaderInstance getGenesisOutline() {
        return genesisOutline;
    }

    @Nullable
    public static ShaderInstance getGenesisBloomBlur() {
        return genesisBloomBlur;
    }

    @Nullable
    public static ShaderInstance getGenesisBloom() {
        return genesisBloom;
    }

    @Nullable
    public static ShaderInstance getGuiBackgroundBlur() {
        return guiBackgroundBlur;
    }

    public static ShaderInstance getColorfulShader() {
        return Objects.requireNonNull(colorfulShader, "Colorful shader not registered");
    }

    public static ShaderInstance getFloridShader() {
        return Objects.requireNonNull(floridShader, "Florid shader not registered");
    }

    public static ShaderInstance getRainbowShader() {
        return Objects.requireNonNull(rainbowShader, "Rainbow shader not registered");
    }

    public static ShaderInstance getHeatWaveShader() {
        return Objects.requireNonNull(heatWaveShader, "HeatWave shader not registered");
    }

    public static ShaderInstance getRibbonShader() {
        return Objects.requireNonNull(ribbonShader, "Ribbon shader not registered");
    }

    public static ShaderInstance getTrailMaskShader() {
        return Objects.requireNonNull(trailMaskShader, "Trail mask shader not registered");
    }

    public static ShaderInstance getMeteorStarShader() {
        return Objects.requireNonNull(meteorStarShader, "Meteor star shader not registered");
    }

    public static ShaderInstance getMeleeTrailShader() {
        return Objects.requireNonNull(meleeTrailShader, "Melee trail shader not registered");
    }

    private static ResourceLocation shader(String name) {
        return ResourceLocation.fromNamespaceAndPath(GenesisLib.MODID, name);
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        ResourceProvider resources = event.getResourceProvider();
        event.registerShader(new ShaderInstance(resources, shader("halo"), DefaultVertexFormat.POSITION_COLOR_NORMAL),
                loaded -> haloShader = loaded);
        event.registerShader(new GenesisShaderInstance(resources, shader("colorful_shader"), DefaultVertexFormat.POSITION_COLOR_TEX),
                loaded -> colorfulShader = loaded);
        event.registerShader(new GenesisShaderInstance(resources, shader("florid_shader"), DefaultVertexFormat.POSITION_TEX),
                loaded -> floridShader = loaded);
        event.registerShader(new GenesisShaderInstance(resources, shader("rainbow_shader"), DefaultVertexFormat.POSITION_TEX),
                loaded -> rainbowShader = loaded);
        event.registerShader(new GenesisShaderInstance(resources, shader("heat_wave"), DefaultVertexFormat.POSITION_TEX),
                loaded -> heatWaveShader = loaded);
        event.registerShader(new GenesisShaderInstance(resources, shader("ribbon"), DefaultVertexFormat.POSITION_COLOR_TEX),
                loaded -> ribbonShader = loaded);
        event.registerShader(new GenesisShaderInstance(resources, shader("trail_mask"), DefaultVertexFormat.NEW_ENTITY),
                loaded -> trailMaskShader = loaded);
        event.registerShader(new ShaderInstance(resources, shader("meteor_star"), DefaultVertexFormat.POSITION_COLOR),
                loaded -> meteorStarShader = loaded);
        event.registerShader(new ShaderInstance(resources, shader("melee_trail"), DefaultVertexFormat.POSITION_COLOR_TEX),
                loaded -> meleeTrailShader = loaded);
        event.registerShader(new ShaderInstance(resources, shader("held_item_outline"), DefaultVertexFormat.POSITION_TEX),
                loaded -> genesisOutline = loaded);
        event.registerShader(new ShaderInstance(resources, shader("held_item_bloom_blur"), DefaultVertexFormat.POSITION_TEX),
                loaded -> genesisBloomBlur = loaded);
        event.registerShader(new ShaderInstance(resources, shader("held_item_bloom"), DefaultVertexFormat.POSITION_TEX),
                loaded -> genesisBloom = loaded);
        event.registerShader(new ShaderInstance(resources, shader("gui_background_blur"), DefaultVertexFormat.POSITION_TEX),
                loaded -> guiBackgroundBlur = loaded);
    }

    public static Minecraft getMinecraft() {
        return Minecraft.getInstance();
    }

    public static boolean setTime(ShaderInstance shader) {
        shader.safeGetUniform("time").set((float) AvaritiaShaders.renderTime);
        return true;
    }

    public static boolean setTime(ShaderInstance shader, float pk) {
        shader.safeGetUniform("time").set(pk);
        return true;
    }

    public static void setMeteorStarTime(float time) {
        if (meteorStarShader != null) {
            meteorStarShader.safeGetUniform("Time").set(time);
        }
    }

    public static void setSlashColors(ShaderInstance shader, float glowR, float glowG, float glowB,
                                      float coreR, float coreG, float coreB) {
        shader.safeGetUniform("slashColor").set(glowR, glowG, glowB, 1.0F);
        shader.safeGetUniform("slashCoreColor").set(coreR, coreG, coreB, 1.0F);
    }

    public static boolean setScreenSize(ShaderInstance shader) {
        var window = getMinecraft().getWindow();
        shader.safeGetUniform("screenSize").set((float) window.getWidth(), (float) window.getHeight());
        return true;
    }
}
