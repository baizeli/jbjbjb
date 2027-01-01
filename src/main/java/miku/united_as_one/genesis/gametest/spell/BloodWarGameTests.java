package miku.united_as_one.genesis.gametest.spell;

import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.api.events.SpellCooldownAddedEvent;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import miku.united_as_one.genesis.content.spell.chaos.blood_war.BloodWarEvents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BloodWarGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void expiryReleasesOnlySpellProtection(GameTestHelper helper) {
        verifyExpiry(helper, false);
        verifyExpiry(helper, true);
        helper.succeed();
    }

    private static void verifyExpiry(GameTestHelper helper, boolean alreadyInvulnerable) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "WarTest")) {
            int kills;

            @Override
            public void kill() {
                kills++;
            }
        };
        player.setInvulnerable(alreadyInvulnerable);
        var data = player.getPersistentData();
        player.setHealth(1);
        data.putInt(BloodWarEvents.LIFE, 2);
        var tick = new LivingEvent.LivingTickEvent(player);
        BloodWarEvents.tick(tick);
        BloodWarEvents.tick(tick);
        helper.assertTrue(data.contains(BloodWarEvents.LIFE) && data.getInt(BloodWarEvents.LIFE) == 0
                && player.getHealth() == player.getMaxHealth() && player.isInvulnerable(), "protected final tick");
        checkEffects(helper, player, true);

        BloodWarEvents.tick(tick);
        BloodWarEvents.tick(tick);
        helper.assertTrue(!data.contains(BloodWarEvents.LIFE) && player.kills == 1, "expire exactly once");
        helper.assertTrue(player.isInvulnerable() == alreadyInvulnerable, "restore previous invulnerability");
        checkEffects(helper, player, false);
    }

    private static void checkEffects(GameTestHelper helper, FakePlayer player, boolean active) {
        var attack = new LivingAttackEvent(player, player.damageSources().generic(), 2);
        BloodWarEvents.protectInvulnerable(attack);
        helper.assertTrue(attack.isCanceled() == active, "attack cancellation");
        var cooldown = new SpellCooldownAddedEvent.Pre(101, SpellRegistry.BLOOD_WAR_SPELL.get(), player, CastSource.SPELLBOOK);
        BloodWarEvents.halveCooldown(cooldown);
        helper.assertTrue(cooldown.getEffectiveCooldown() == (active ? 50 : 101), "blood war cooldown");
    }
}
