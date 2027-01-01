package miku.united_as_one.genesis.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntFunction;

/** One entry per owner per frame. A null value means only unheld projectiles were seen. */
final class ProjectileOwners<T> {
    private final Map<UUID, T> held = new HashMap<>();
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
