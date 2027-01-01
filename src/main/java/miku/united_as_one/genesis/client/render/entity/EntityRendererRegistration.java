package miku.united_as_one.genesis.client.render.entity;

import io.redspace.ironsspellbooks.entity.mobs.keeper.KeeperRenderer;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.client.render.entity.dagger.BloodDaggerRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.DeathLaserRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.MeleeDamageTextRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.MeleeProjBaseRenderer;
import miku.united_as_one.genesis.client.render.entity.meteor.MeteorProjectileRenderer;
import miku.united_as_one.genesis.client.render.entity.meteor.MeteorShockwaveRenderer;
import miku.united_as_one.genesis.client.render.entity.meteor.MeteorStarRenderer;
import miku.united_as_one.genesis.client.render.entity.mithril.MithrilImpactRingRenderer;
import miku.united_as_one.genesis.client.render.entity.mithril.MithrilMeleeSlashRenderer;
import miku.united_as_one.genesis.client.render.entity.iron.ThrownIronRenderer;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.entity.spell.thunder.DeathLaserEntity;
import net.minecraft.client.renderer.entity.WardenRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EntityRendererRegistration {
    private EntityRendererRegistration() {
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityRegistry.THROWN_IRON.get(), ThrownIronRenderer::new);
        event.registerEntityRenderer(EntityRegistry.SUMMONED_KEEPER.get(), KeeperRenderer::new);
        event.registerEntityRenderer(EntityRegistry.SUMMONED_WARDEN.get(), WardenRenderer::new);
        event.registerEntityRenderer(EntityRegistry.PROTECTED_ZOMBIE_DUMMY.get(), ZombieRenderer::new);

        event.registerEntityRenderer(EntityRegistry.BLOOD_DAGGER_PROJECTILE.get(), BloodDaggerRenderer::new);
        event.registerEntityRenderer(EntityRegistry.BLOOD_FIELD.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.BLOOD_BOSS_FIRE_ERUPTION_AOE.get(), NoopRenderer::new);

        event.registerEntityRenderer(EntityRegistry.METEOR_PROJECTILE.get(), MeteorProjectileRenderer::new);
        event.registerEntityRenderer(EntityRegistry.METEOR_STAR.get(), MeteorStarRenderer::new);
        event.registerEntityRenderer(EntityRegistry.METEOR_SHOCKWAVE.get(), MeteorShockwaveRenderer::new);
        DeathLaserEntity.setCollisionParticles(DeathLaserRenderer::spawnCollisionParticles);
        event.registerEntityRenderer(EntityRegistry.DEATH_LASER.get(), DeathLaserRenderer::new);

        event.registerEntityRenderer(EntityRegistry.MITHRIL_IMPACT_RING.get(), MithrilImpactRingRenderer::new);
        event.registerEntityRenderer(EntityRegistry.MITHRIL_MELEE_SLASH.get(), MithrilMeleeSlashRenderer::new);
        event.registerEntityRenderer(EntityRegistry.MELEE_PROJ_BASE.get(), MeleeProjBaseRenderer::new);
        event.registerEntityRenderer(EntityRegistry.MELEE_DAMAGE_TEXT.get(), MeleeDamageTextRenderer::new);
    }
}
