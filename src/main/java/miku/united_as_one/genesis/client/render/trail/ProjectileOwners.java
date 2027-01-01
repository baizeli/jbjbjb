package miku.united_as_one.genesis.client.render.trail;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntFunction;

/** One entry per owner per frame. A null value means only unheld projectiles were seen. */
final class ProjectileOwners<T> {
    // Reuse the occupied slots across frames without allocating one node per owner.
    private final Map<UUID, T> held = new Object2ObjectOpenHashMap<>();
    private final ToIntFunction<T> id;

    ProjectileOwners(ToIntFunction<T> id) {
        this.id = id;
    }

    void include(UUID owner, T projectile, boolean heldByOwner) {
        if (owner == null) return;
        if (!heldByOwner) {
            held.putIfAbsent(owner, null);
            return;
        }
        T previous = held.get(owner);
        if (previous == null || id.applyAsInt(projectile) > id.applyAsInt(previous)) {
            held.put(owner, projectile);
        }
    }

    boolean hasOwned(UUID owner) {
        return held.containsKey(owner);
    }

    T newestHeld(UUID owner) {
        return held.get(owner);
    }

    void clear() {
        held.clear();
    }
}
