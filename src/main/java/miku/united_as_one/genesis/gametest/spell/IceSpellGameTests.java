package miku.united_as_one.genesis.gametest.spell;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import io.redspace.ironsspellbooks.entity.spells.ice_spike.IceSpikeEntity;
import io.redspace.ironsspellbooks.entity.spells.ice_tomb.IceTombEntity;
import io.redspace.ironsspellbooks.entity.spells.ray_of_frost.RayOfFrostVisualEntity;
import io.redspace.ironsspellbooks.entity.spells.target_area.TargetedAreaEntity;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IceSpellGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void heightTeamsAndBurial(GameTestHelper helper) {
        var level = helper.getLevel();
        var caster = helper.spawn(EntityType.COW, 0, 76, 0);
        var ally = helper.spawn(EntityType.COW, 2, 76, 0);
        var inside = helper.spawn(EntityType.COW, 3, 76, 0);
        var upper = helper.spawn(EntityType.COW, 0, 83, 0);
        var lower = helper.spawn(EntityType.COW, 0, 69, 0);
        var outside = helper.spawn(EntityType.COW, 1, 83, 0);
        var area = caster.getBoundingBox().inflate(12);
        var board = level.getScoreboard();
        var team = board.addPlayerTeam("ice" + caster.getId());
        board.addPlayerToTeam(caster.getScoreboardName(), team);
        board.addPlayerToTeam(ally.getScoreboardName(), team);
        try {
            var data = new MagicData();
            SpellRegistry.FROST_THRUST_ARRAY.get().onCast(level, 1, caster, CastSource.MOB, data);
            var spikes = level.getEntitiesOfClass(IceSpikeEntity.class, area);
            helper.assertTrue(spikes.size() == 2 && level.getEntitiesOfClass(RayOfFrostVisualEntity.class, area).size() == 2,
                    "one spike and ray per valid target");
            for (var target : List.of(inside, upper)) {
                helper.assertTrue(target.getHealth() < target.getMaxHealth(), "frost damage");
                helper.assertTrue(spikes.stream().anyMatch(spike -> spike.getSpikeSize() == 3
                        && spike.position().distanceToSqr(target.position().add(0.5, 0, 0.5)) < 1.0E-6), "spike position");
            }
            for (var target : List.of(ally, lower, outside, caster)) {
                helper.assertTrue(target.getHealth() == target.getMaxHealth(), "team, range or height exclusion");
            }

            inside.getAttribute(Attributes.MAX_HEALTH).setBaseValue(240);
            inside.setHealth(240);
            inside.invulnerableTime = 0;
            data.setMana(750);
            data.setAdditionalCastData(new TargetEntityCastData(inside));
            SpellRegistry.SNOW_BURIAL.get().onCast(level, 1, caster, CastSource.MOB, data);
            helper.assertTrue(data.getMana() == 0 && inside.getHealth() < 240 && inside.isAlive(), "burial cost and damage");
            helper.assertTrue(inside.getVehicle() instanceof IceTombEntity tomb && tomb.getOwner() == caster, "ice tomb");
            helper.assertTrue(!ally.isPassenger() && ally.getHealth() == ally.getMaxHealth(), "friendly burial");
        } finally {
            board.removePlayerTeam(team);
            for (var type : List.of(IceTombEntity.class, IceSpikeEntity.class, RayOfFrostVisualEntity.class, TargetedAreaEntity.class)) {
                level.getEntitiesOfClass(type, area).forEach(Entity::discard);
            }
            for (var entity : List.of(caster, ally, inside, upper, lower, outside)) entity.discard();
        }
        helper.succeed();
    }

    private IceSpellGameTests() {
    }
}
