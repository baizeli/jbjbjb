package miku.united_as_one.genesis.client.render.cosmic;

import miku.bai_ze_li.genesis.GenesisLib;
import miku.bai_ze_li.genesis.api.render.cosmic.AvaritiaShaders;
import miku.bai_ze_li.genesis.api.render.cosmic.CCUniform;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.event.TextureStitchEvent;

/** The item and melee shaders use different uniform layouts for the same ten sprites. */
public final class CosmicAtlas {
    private static final float[] TRAIL_UVS = new float[40];
    private static CCUniform uploadedTo;

    private CosmicAtlas() {}

    public static void onStitched(TextureStitchEvent.Post event) {
        TextureAtlas atlas = event.getAtlas();
        if (!InventoryMenu.BLOCK_ATLAS.equals(atlas.location())) return;
        for (int i = 0; i < 10; i++) {
            TextureAtlasSprite sprite = atlas.getSprite(ResourceLocation.fromNamespaceAndPath(GenesisLib.MODID, "item/misc/cosmic_" + i));
            writeUvs(AvaritiaShaders.COSMIC_UVS, TRAIL_UVS, i * 4,
                    sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1());
        }
        uploadedTo = null;
        CosmicBakedModel.clearDeferredHandItems();
    }

    static void writeUvs(float[] item, float[] trail, int offset, float u0, float v0, float u1, float v1) {
        item[offset] = trail[offset] = u0;
        item[offset + 1] = trail[offset + 2] = v0;
        item[offset + 2] = trail[offset + 1] = u1;
        item[offset + 3] = trail[offset + 3] = v1;
    }

    public static void applyItemUvs() {
        if (uploadedTo != AvaritiaShaders.cosmicUVs) {
            // CCUniform retains its argument. Updating that same array would hide a restitch.
            AvaritiaShaders.cosmicUVs.set(AvaritiaShaders.COSMIC_UVS.clone());
            uploadedTo = AvaritiaShaders.cosmicUVs;
        }
    }

    public static void applyTrailUvs(ShaderInstance shader) {
        shader.safeGetUniform("starUV").set(TRAIL_UVS);
    }
}
