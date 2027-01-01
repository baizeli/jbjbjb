package miku.united_as_one.genesis.content.item.tool.divine;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class DivineMetalEvents {
    private DivineMetalEvents() {
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof WitherSkeleton witherSkeleton)) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }

        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty()) weapon = player.getOffhandItem();
        if (!(weapon.getItem() instanceof DivineMetalAxe) && !weapon.is(ItemRegistry.DIVINE_METAL_SWORD.get())) return;
        boolean found = false;
        var iterator = event.getDrops().iterator();
        while (iterator.hasNext()) {
            ItemStack drop = iterator.next().getItem();
            if (!drop.is(Items.WITHER_SKELETON_SKULL)) continue;
            if (found) iterator.remove();
            else drop.setCount(1);
            found = true;
        }
        if (found) return;
        event.getDrops().add(new ItemEntity(
                witherSkeleton.level(),
                witherSkeleton.getX(),
                witherSkeleton.getY(),
                witherSkeleton.getZ(),
                new ItemStack(Items.WITHER_SKELETON_SKULL)
        ));
    }
}
