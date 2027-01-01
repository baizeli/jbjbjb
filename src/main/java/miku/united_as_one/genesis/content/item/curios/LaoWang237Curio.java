package miku.united_as_one.genesis.content.item.curios;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.compat.curios.GenesisCurios;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public class LaoWang237Curio extends GenesisCurioItem {
    private static final float PIG_DROP_CHANCE = 0.02F;

    public LaoWang237Curio(Properties properties) {
        super(properties);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        var victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (victim.getType() == EntityType.PIG && victim.getRandom().nextFloat() < PIG_DROP_CHANCE) {
            drop(event, ItemRegistry.LAO_WANG_237.get());
        }
        if (event.getSource().getEntity() instanceof Player killer
                && GenesisCurios.has(killer, ItemRegistry.LAO_WANG_237.get())) {
            drop(event, Items.PORKCHOP);
        }
    }

    private static void drop(LivingDropsEvent event, Item item) {
        var victim = event.getEntity();
        event.getDrops().add(new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(),
                new ItemStack(item)));
    }
}
