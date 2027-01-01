package miku.united_as_one.genesis.content.spell.chaos.reverse_plague;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server-thread only. Persist the forward links; rebuild the reverse index through bind(). */
public final class ReversePlagueBindings extends SavedData {
    static final String REMAINING_TIME = Genesis.MOD_ID + ":remaining_time";
    private static final String DATA_ID = Genesis.MOD_ID + "_reverse_plague";
    private static final int LONGS_PER_LINK = 4;
    private final Map<UUID, UUID> targets = new HashMap<>();
    private final Map<UUID, Set<UUID>> casters = new HashMap<>();

    // All dimensions share the save, but entity resolution stays local to the effect's level.
    public static ReversePlagueBindings get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(ReversePlagueBindings::load, ReversePlagueBindings::new, DATA_ID);
    }

    static ReversePlagueBindings load(CompoundTag tag) {
        long[] links = tag.getLongArray("Links");
        if (links.length % LONGS_PER_LINK != 0) {
            throw new IllegalArgumentException("Incomplete reverse plague UUID pair");
        }
        var bindings = new ReversePlagueBindings();
        for (int i = 0; i < links.length; i += LONGS_PER_LINK) {
            bindings.bind(new UUID(links[i], links[i + 1]), new UUID(links[i + 2], links[i + 3]));
        }
        bindings.setDirty(false);
        return bindings;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        // Store only the two UUIDs per link, without per-entry tags or UUID strings.
        long[] links = new long[targets.size() * LONGS_PER_LINK];
        int i = 0;
        for (var entry : targets.entrySet()) {
            UUID caster = entry.getKey();
            UUID target = entry.getValue();
            links[i++] = caster.getMostSignificantBits();
            links[i++] = caster.getLeastSignificantBits();
            links[i++] = target.getMostSignificantBits();
            links[i++] = target.getLeastSignificantBits();
        }
        tag.putLongArray("Links", links);
        return tag;
    }

    public boolean isEmpty() {
        return targets.isEmpty();
    }

    public void bind(UUID caster, UUID target) {
        UUID previous = targets.put(caster, target);
        if (target.equals(previous)) return;
        if (previous != null) unlink(caster, previous);
        casters.computeIfAbsent(target, ignored -> new HashSet<>()).add(caster);
        setDirty();
    }

    public void remove(UUID caster) {
        UUID target = targets.remove(caster);
        if (target == null) return;
        unlink(caster, target);
        setDirty();
    }

    private void unlink(UUID caster, UUID target) {
        Set<UUID> group = casters.get(target);
        group.remove(caster);
        if (group.isEmpty()) casters.remove(target);
    }

    @Nullable
    public UUID targetOf(UUID caster) {
        return targets.get(caster);
    }

    /** Return the original recipient, a transfer destination, or null to block the effect. */
    @Nullable
    public LivingEntity recipient(ServerLevel level, LivingEntity original, MobEffectCategory category) {
        if (targets.isEmpty()) return original;
        LivingEntity target = activeTarget(level, original);
        if (target == null) {
            return category == MobEffectCategory.BENEFICIAL && blocksBenefit(level, original) ? null : original;
        }
        if (category != MobEffectCategory.HARMFUL) return null;

        // Brent's cycle detection follows just this chain, even if a short cycle starts downstream.
        // Keep a checkpoint every 1, 2, 4, ... edges without allocating a visited set.
        LivingEntity checkpoint = original;
        int distance = 0;
        int window = 1;
        while (target != checkpoint) {
            LivingEntity next = activeTarget(level, target);
            if (next == null) return target;
            if (++distance == window) {
                checkpoint = target;
                window <<= 1;
                distance = 0;
            }
            target = next;
        }
        return null;
    }

    /** The old lookup only included pairs whose two endpoints resolved in this level. */
    @Nullable
    public LivingEntity activeTarget(ServerLevel level, LivingEntity caster) {
        UUID id = caster.getUUID();
        UUID target = targetOf(id);
        if (target == null) return null;
        if (level.getEntity(id) == caster && level.getEntity(target) instanceof LivingEntity living
                && active(level, living)) {
            return living;
        }
        remove(id);
        return null;
    }

    public boolean blocksBenefit(ServerLevel level, LivingEntity target) {
        UUID id = target.getUUID();
        Set<UUID> group = casters.get(id);
        if (group == null || level.getEntity(id) != target) return false;
        for (UUID caster : group) {
            if (level.getEntity(caster) instanceof LivingEntity) return active(level, target);
        }
        return false;
    }

    private static boolean active(ServerLevel level, LivingEntity target) {
        return target.getPersistentData().getLong(REMAINING_TIME) >= level.getGameTime();
    }
}
