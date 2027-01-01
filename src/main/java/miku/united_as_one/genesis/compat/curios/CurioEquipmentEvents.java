package miku.united_as_one.genesis.compat.curios;

import miku.bai_ze_li.genesis.api.equipment.EquipmentStatsManager;
import miku.united_as_one.genesis.Genesis;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class CurioEquipmentEvents {
    private CurioEquipmentEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void syncCurios(OnDatapackSyncEvent event) {
        for (var player : event.getPlayers()) {
            CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
                for (var group : handler.getCurios().values()) {
                    var stacks = group.getStacks();
                    for (int index = 0, count = stacks.getSlots(); index < count; index++) {
                        var stack = stacks.getStackInSlot(index);
                        if (!stack.isEmpty()) {
                            EquipmentStatsManager.refreshCurio(player, stack, group.getIdentifier(), index);
                        }
                    }
                }
            });
            GenesisCurios.invalidate(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void modifyCurioAttributes(CurioAttributeModifierEvent event) {
        var stack = event.getItemStack();
        if (!EquipmentStatsManager.controlsCurio(stack)) return;
        // Curios mutates its own copy, so iterating the original keys needs no temporary set.
        for (var attribute : event.getOriginalModifiers().keySet()) event.removeAttribute(attribute);
        var slot = event.getSlotContext();
        EquipmentStatsManager.curioModifiers(stack, slot.identifier(), slot.index()).forEach(event::addModifier);
    }
}
