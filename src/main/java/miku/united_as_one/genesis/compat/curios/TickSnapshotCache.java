package miku.united_as_one.genesis.compat.curios;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

// One logical level, accessed only on its game thread. Retain at most one tick of queries.
final class TickSnapshotCache<K, V> {
    private final Map<K, V> entries = new IdentityHashMap<>();
    private long currentTick;

    V get(K key, long tick, Supplier<V> loader) {
        if (tick != currentTick) {
            entries.clear();
            currentTick = tick;
        }
        V value = entries.get(key);
        if (value == null) {
            value = loader.get();
            entries.put(key, value);
        }
        return value;
    }

    void invalidate(K key) {
        entries.remove(key);
    }
}
