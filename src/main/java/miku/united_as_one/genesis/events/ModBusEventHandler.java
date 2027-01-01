package miku.united_as_one.genesis.events;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.spell.fire.SummonedKeeperEntity;
import miku.united_as_one.genesis.content.entity.spell.eldritch.SummonedWardenEntity;
import miku.united_as_one.genesis.content.entity.protected_zombie.ProtectedZombieDummy;
import miku.united_as_one.genesis.registries.EntityRegistry;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModBusEventHandler {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(EntityRegistry.SUMMONED_KEEPER.get(), SummonedKeeperEntity.createAttributes().build());
        event.put(EntityRegistry.SUMMONED_WARDEN.get(), SummonedWardenEntity.createAttributes().build());
        event.put(EntityRegistry.PROTECTED_ZOMBIE_DUMMY.get(), ProtectedZombieDummy.createAttributes().build());
    }

    private ModBusEventHandler() {
    }
}
