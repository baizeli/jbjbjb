package miku.united_as_one.genesis.compat.curios;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

/** Owned by one logical level and accessed on its game thread. Keys use identity even after a respawn. */
final class TickSnapshotCache<K, V> {
    private final Function<K, V> loader;
    private long currentTick;
    private K firstKey;
    private V firstValue;
    private Map<K, V> others;

    TickSnapshotCache(Function<K, V> loader) {
        this.loader = loader;
    }

    V get(K key, long tick) {
        if (tick == currentTick && key == firstKey) return firstValue;
        return lookup(key, tick);
    }

    private V lookup(K key, long tick) {
        if (tick != currentTick) {
            currentTick = tick;
            firstKey = null;
            firstValue = null;
            if (others != null && !others.isEmpty()) others.clear();
        }
        if (others != null) {
            V value = others.get(key);
            if (value != null) return value;
        }
        V loaded = loader.apply(key);
        if (firstKey == null) {
            firstKey = key;
            firstValue = loaded;
        } else {
            if (others == null) others = new IdentityHashMap<>(4);
            others.put(key, loaded);
        }
        return loaded;
    }

    void invalidate(K key) {
        if (key == firstKey) {
            firstKey = null;
            firstValue = null;
        } else if (others != null) {
            others.remove(key);
        }
    }
}
