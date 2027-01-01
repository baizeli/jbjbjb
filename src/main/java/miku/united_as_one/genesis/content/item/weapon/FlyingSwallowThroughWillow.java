package miku.united_as_one.genesis.content.item.weapon;

import miku.united_as_one.genesis.client.render.item.FlyingSwallowExtension;
import miku.united_as_one.genesis.content.particle.GenesisParticles;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

@SuppressWarnings("removal")
public class FlyingSwallowThroughWillow extends SwordItem implements GeoItem {
    static final String FALL_IMMUNITY = "FlyingSwallowFallImmunity";
    private static final double DASH_SPEED = 3;
    private static final double TRAIL_LENGTH = 6;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public FlyingSwallowThroughWillow() {
        super(
                new ForgeTier(
                        0,
                        1451,
                        12.0F,
                        0.0F,
                        35,
                        BlockTags.NEEDS_STONE_TOOL,
                        () -> Ingredient.of(ForgeRegistries.ITEMS.getValue(new ResourceLocation("irons_spellbooks", "arcane_ingot")))
                ),
                0,
                0.0F,
                new Item.Properties().rarity(Rarity.EPIC).fireResistant()
        );
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        Vec3 look = player.getLookAngle();
        player.push(look.x * DASH_SPEED, look.y * DASH_SPEED, look.z * DASH_SPEED);
        if (level instanceof ServerLevel server) {
            server.sendParticles(GenesisParticles.FLYING_SWALLOW_TRAIL.get(),
                    player.getX(), player.getY(), player.getZ(), 0,
                    look.x * TRAIL_LENGTH, look.y * TRAIL_LENGTH, look.z * TRAIL_LENGTH, 1);
        }
        player.getPersistentData().putLong(FALL_IMMUNITY, level.getGameTime() + 60);
        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new FlyingSwallowExtension());
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }
}
