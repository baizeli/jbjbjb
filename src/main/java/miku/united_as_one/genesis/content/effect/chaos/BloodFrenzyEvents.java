package miku.united_as_one.genesis.content.effect.chaos;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.effect.EffectRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class BloodFrenzyEvents {
    private BloodFrenzyEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.START && event.player instanceof ServerPlayer player
                && player.hasEffect(EffectRegistry.BLOOD_FRENZY.get())) {
            BloodFrenzyEffect.pullTowardsTargets(player);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        var effect = EffectRegistry.BLOOD_FRENZY.get();
        boolean attack = event.getSource().getEntity() instanceof LivingEntity attacker && attacker.hasEffect(effect);
        boolean defend = event.getEntity().hasEffect(effect);
        if (attack != defend) {
            event.setAmount(event.getAmount() * (attack ? 2.0F : 0.5F));
        }
    }
}
