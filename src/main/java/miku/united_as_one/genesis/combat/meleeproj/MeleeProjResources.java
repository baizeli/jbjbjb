package miku.united_as_one.genesis.combat.meleeproj;

import io.netty.handler.codec.DecoderException;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import miku.bai_ze_li.genesis.GenesisLib;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.resources.ResourceLocation;

public final class MeleeProjResources {
    public static final ResourceLocation TRAIL_9 = new ResourceLocation(GenesisLib.MODID, "textures/images/mithril_trail_9.png");
    public static final ResourceLocation TRAIL_6 = new ResourceLocation(GenesisLib.MODID, "textures/images/mithril_trail_6.png");
    public static final ResourceLocation COLOR_1 = new ResourceLocation(GenesisLib.MODID, "textures/images/mithril_color1.png");
    public static final ResourceLocation COLOR_7 = new ResourceLocation(GenesisLib.MODID, "textures/images/mithril_color7.png");
    public static final ResourceLocation WHITE = new ResourceLocation(GenesisLib.MODID, "textures/images/mithril_white.png");
    public static final ResourceLocation COLOR_MAP4 = new ResourceLocation(GenesisLib.MODID, "textures/images/mithril_color_map4.png");
    public static final ResourceLocation MAP_2 = new ResourceLocation(GenesisLib.MODID, "textures/images/mithril_map_2.png");
    public static final ResourceLocation BLOOD_COLOR = Genesis.id("textures/images/trail_blood.png");

    // Wire IDs start at one. Zero carries a full location for custom textures.
    private static final List<ResourceLocation> TEXTURES = List.of(
            TRAIL_9, TRAIL_6, COLOR_1, COLOR_7, WHITE, COLOR_MAP4, MAP_2, BLOOD_COLOR);

    static void writeTexture(FriendlyByteBuf buffer, ResourceLocation texture) {
        int id = TEXTURES.indexOf(texture) + 1;
        buffer.writeByte(id);
        if (id == 0) {
            buffer.writeResourceLocation(texture);
        }
    }

    static ResourceLocation readTexture(FriendlyByteBuf buffer) {
        int id = buffer.readUnsignedByte();
        if (id == 0) {
            return buffer.readResourceLocation();
        }
        if (id > TEXTURES.size()) {
            throw new DecoderException("Unknown melee texture " + id);
        }
        return TEXTURES.get(id - 1);
    }

    private MeleeProjResources() {
    }
}
