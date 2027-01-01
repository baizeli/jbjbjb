package miku.united_as_one.genesis.data.equipment;

import miku.bai_ze_li.genesis.api.equipment.EquipmentStatsManager;
import miku.united_as_one.genesis.Genesis;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class EquipmentStatsEvents {
    private EquipmentStatsEvents() {
    }

    @SubscribeEvent
    public static void syncEquipmentStats(OnDatapackSyncEvent event) {
        EquipmentStatsManager.refreshPlayers(event.getPlayers());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void modifyItemAttributes(ItemAttributeModifierEvent event) {
        var slot = EquipmentStatsManager.slotModifiers(event.getItemStack(), event.getSlotType());
        for (var attribute : slot.controlled()) event.removeAttribute(attribute);
        if (!slot.modifiers().isEmpty()) slot.modifiers().forEach(event::addModifier);
    }
}
