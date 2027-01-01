package miku.united_as_one.genesis.client.render.armor;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.armor.GenesisArmorItem;
import miku.united_as_one.genesis.content.item.armor.GenesisArmorMaterials;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GenesisArmorExtension implements IClientItemExtensions {
    private static final ModelLayerLocation CHAOS = new ModelLayerLocation(Genesis.id("chaos_spell"), "armor");
    private static int generation;
    private final GenesisArmorItem armor;
    private int bakedGeneration = -1;
    private GeoArmorRenderer<GenesisArmorItem> geo;
    private ChaosSpellArmorModel chaos;

    public GenesisArmorExtension(GenesisArmorItem armor) {
        this.armor = armor;
    }

    @SubscribeEvent
    public static void registerModels(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CHAOS, ChaosSpellArmorModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        generation++;
        for (String skin : event.getSkins()) {
            LivingEntityRenderer<Player, ? extends EntityModel<Player>> player = event.getSkin(skin);
            if (player != null) addGlow(event, player);
        }
        LivingEntityRenderer<ArmorStand, ? extends EntityModel<ArmorStand>> stand = event.getRenderer(EntityType.ARMOR_STAND);
        if (stand != null) addGlow(event, stand);
    }

    private static <T extends LivingEntity, M extends EntityModel<T>> void addGlow(
            EntityRenderersEvent.AddLayers event, LivingEntityRenderer<T, M> renderer) {
        renderer.addLayer(new ChaosSpellArmorGlowLayer<>(renderer, event.getContext().bakeLayer(CHAOS)));
    }

    public static GeoArmorRenderer<GenesisArmorItem> createGeoRenderer(GenesisArmorItem armor) {
        if (armor.genesisMaterial() == GenesisArmorMaterials.CHAOS_SPELL) return null;
        String name = armor.genesisMaterial().getName();
        var renderer = new GeoArmorRenderer<>(new GenesisArmorModel(name + "_armor", name, name + "_armor"));
        if (armor.genesisMaterial() == GenesisArmorMaterials.CELESTIAL_SOURCE_SPELL
                && armor.getType() == ArmorItem.Type.CHESTPLATE) {
            renderer.addRenderLayer(new CelestialSourceRingLayer(renderer));
        }
        return renderer;
    }

    @Override
    public Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        if (armor.genesisMaterial() != GenesisArmorMaterials.CHAOS_SPELL) {
            return IClientItemExtensions.super.getGenericArmorModel(entity, stack, slot, original);
        }
        if (bakedGeneration != generation) {
            chaos = new ChaosSpellArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(CHAOS));
            bakedGeneration = generation;
        }
        chaos.copyFrom(original, ChaosSpellArmorModel.mask(slot));
        return chaos;
    }

    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        if (armor.genesisMaterial() == GenesisArmorMaterials.CHAOS_SPELL) return original;
        if (bakedGeneration != generation) {
            geo = createGeoRenderer(armor);
            bakedGeneration = generation;
        }
        geo.prepForRender(entity, stack, slot, original);
        return geo;
    }
}
