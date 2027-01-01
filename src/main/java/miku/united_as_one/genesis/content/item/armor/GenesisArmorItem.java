package miku.united_as_one.genesis.content.item.armor;

import io.redspace.ironsspellbooks.item.armor.ExtendedArmorItem;
import miku.united_as_one.genesis.client.render.armor.GenesisArmorExtension;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

import java.util.function.Consumer;

public final class GenesisArmorItem extends ExtendedArmorItem {
    private static final RawAnimation RING = RawAnimation.begin().thenLoop("celestial_source_spell_ring.animation");
    private final GenesisArmorMaterials material;

    public GenesisArmorItem(GenesisArmorMaterials material, Type type, Properties properties) {
        super(material, type, properties);
        this.material = material;
    }

    public GenesisArmorMaterials genesisMaterial() {
        return material;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return material.texture();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        // Item invokes this before the subclass constructor assigns the material.
        consumer.accept(new GenesisArmorExtension(this));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public GeoArmorRenderer<?> supplyRenderer() {
        return GenesisArmorExtension.createGeoRenderer(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        if (material == GenesisArmorMaterials.CELESTIAL_SOURCE_SPELL && getType() == Type.CHESTPLATE) {
            controllers.add(new AnimationController<>(this, "celestial_source_spell_ring", 0, state -> {
                state.getController().setAnimation(RING);
                return PlayState.CONTINUE;
            }));
        }
    }
}
