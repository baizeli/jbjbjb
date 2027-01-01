package miku.united_as_one.genesis.compat.curios;

import java.util.concurrent.atomic.AtomicInteger;

public final class TickSnapshotCacheTest {
    private TickSnapshotCacheTest() {
    }

    public static void main(String[] args) {
        AtomicInteger loads = new AtomicInteger();
        var cache = new TickSnapshotCache<String, Integer>(key -> loads.incrementAndGet());
        String player = "player";
        String clone = new String(player);
        assertEquals(1, cache.get(player, 0));
        for (int i = 0; i < 100; i++) assertEquals(1, cache.get(player, 0));
        assertEquals(2, cache.get(clone, 0));
        assertEquals(1, cache.get(player, 0));
        cache.invalidate(player);
        assertEquals(2, cache.get(clone, 0));
        assertEquals(3, cache.get("other", 0));
        assertEquals(4, cache.get(player, 0));
        cache.invalidate(clone);
        assertEquals(5, cache.get(clone, 0));
        assertEquals(4, cache.get(player, 0));
        assertEquals(6, cache.get(clone, 1));
        assertEquals(7, cache.get(player, 1));
        assertEquals(8, cache.get(player, 0));
        assertEquals(9, cache.get(clone, 0));

        var client = new TickSnapshotCache<String, Integer>(key -> loads.incrementAndGet());
        assertEquals(10, client.get(player, 0));
        assertEquals(8, cache.get(player, 0));
        assertEquals(10, loads.get());
    }

    private static void assertEquals(int expected, int actual) {
        if (expected != actual) {
            throw new AssertionError("expected " + expected + ", got " + actual);
        }
    }
}
