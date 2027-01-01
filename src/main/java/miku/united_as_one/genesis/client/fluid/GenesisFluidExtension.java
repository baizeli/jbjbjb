package miku.united_as_one.genesis.client.fluid;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import io.redspace.ironsspellbooks.fluids.SimpleTintedClientFluidType;
import miku.united_as_one.genesis.content.fluid.GenesisFluidType;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import org.joml.Vector3f;

public record GenesisFluidExtension(GenesisFluidType fluid) implements IClientFluidTypeExtensions {
    private static final ResourceLocation OVERLAY = ResourceLocation.withDefaultNamespace("textures/misc/underwater.png");

    public static IClientFluidTypeExtensions innateInk() {
        return new SimpleTintedClientFluidType(ResourceLocation.fromNamespaceAndPath("forge", "block/milk_still"), 0xF7DF91);
    }

    @Override
    public ResourceLocation getStillTexture() {
        return fluid.still();
    }

    @Override
    public ResourceLocation getFlowingTexture() {
        return fluid.flowing();
    }

    @Override
    public ResourceLocation getRenderOverlayTexture(Minecraft minecraft) {
        return OVERLAY;
    }

    @Override
    public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                  float darkenWorldAmount, Vector3f color) {
        return switch (fluid.kind()) {
            case SOURCE -> color.set(33 / 255F, 154 / 255F, 1);
            case BLACKWATER -> color.set(5 / 255F);
            case BLOOD -> color.set(150 / 255F, 0, 0);
        };
    }

    @Override
    public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick,
                                float nearDistance, float farDistance, FogShape shape) {
        RenderSystem.setShaderFogStart(-8);
        RenderSystem.setShaderFogEnd(switch (fluid.kind()) {
            case SOURCE -> 15F;
            case BLACKWATER -> 3F;
            case BLOOD -> 12F;
        });
        RenderSystem.setShaderFogShape(fluid.kind() == GenesisFluidType.Kind.BLACKWATER
                ? FogShape.SPHERE : FogShape.CYLINDER);
    }
}
