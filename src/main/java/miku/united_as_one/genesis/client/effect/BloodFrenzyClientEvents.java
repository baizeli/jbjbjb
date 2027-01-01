package miku.united_as_one.genesis.client.effect;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.effect.EffectRegistry;
import miku.united_as_one.genesis.content.effect.chaos.BloodFrenzyEffect;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, value = Dist.CLIENT)
public final class BloodFrenzyClientEvents {
    private BloodFrenzyClientEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !event.player.level().isClientSide) {
            return;
        }
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || event.player != player || !player.hasEffect(EffectRegistry.BLOOD_FRENZY.get())) {
            return;
        }
        var targets = BloodFrenzyEffect.pullTowardsTargets(player);
        var gameMode = minecraft.gameMode;
        if (gameMode != null && player.getAttackStrengthScale(0) >= 1.0F) {
            for (var target : targets) {
                gameMode.attack(player, target);
            }
        }
    }
}
