package miku.united_as_one.genesis.client.render.trail;

import org.junit.jupiter.api.Test;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProjectileOwnersTest {
    @Test
    void ownershipAndHeldStateAreIndependent() {
        var owners = new ProjectileOwners<Integer>(Integer::intValue);
        var first = new UUID(1, 2);
        var second = new UUID(3, 4);
        owners.include(null, 5, true);
        owners.include(first, 17, false);
        owners.include(first, 18, false);
        assertFalse(owners.hasOwned(null));
        assertTrue(owners.hasOwned(first));
        assertNull(owners.newestHeld(first));
        owners.include(first, 7, true);
        owners.include(first, 6, true);
        owners.include(first, 24, false);
        owners.include(second, 42, true);
        assertEquals(7, owners.newestHeld(first));
        assertEquals(42, owners.newestHeld(second));
        owners.clear();
        assertFalse(owners.hasOwned(first));
        assertNull(owners.newestHeld(second));
        owners.include(second, 3, false);
        assertTrue(owners.hasOwned(second));
        assertNull(owners.newestHeld(second));
    }

    @Test
    void matchesFullScanForShuffledMultiplayerFrames() {
        record Shot(UUID owner, int id, boolean held) {}
        var owners = new ProjectileOwners<Shot>(Shot::id);
        var random = new Random(1841);
        Shot[] shots = new Shot[64];
        for (int frame = 0; frame < 200; frame++) {
            owners.clear();
            for (int i = 0; i < shots.length; i++) {
                Shot shot = new Shot(new UUID(0, random.nextInt(12)), random.nextInt(), random.nextBoolean());
                shots[i] = shot;
                owners.include(shot.owner, shot, shot.held);
            }
            for (int player = 0; player < 16; player++) {
                UUID id = new UUID(0, player);
                boolean any = false;
                Shot newest = null;
                for (Shot shot : shots) {
                    if (!id.equals(shot.owner)) continue;
                    any = true;
                    if (shot.held && (newest == null || shot.id > newest.id)) newest = shot;
                }
                assertEquals(any, owners.hasOwned(id));
                assertSame(newest, owners.newestHeld(id));
            }
        }
    }
}
