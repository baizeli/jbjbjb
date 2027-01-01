package miku.united_as_one.genesis.client.spellhud.animation;

import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState.SelectionSignal;
import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState.SelectionSource;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SpellCardEngineTest implements SpellCardDraw {
    private final SpellCardEngine engine = new SpellCardEngine(true);
    private final List<Integer> ghosts = new ArrayList<>();
    private final EnumSet<Effect> effects = EnumSet.noneOf(Effect.class);
    private final float[] cooldowns = new float[8];

    SpellCardEngineTest() {
        List<SpellBook.CardDefinition> cards = new ArrayList<>();
        for (int i = 0; i < cooldowns.length; i++)
            cards.add(new SpellBook.CardDefinition("repeated", 0xABCD, i % 2));
        engine.configureSpellBook(new SpellBook(1, cards));
    }

    @Test
    void fadesUseEventTimeAndCanReverseWithoutJumping() {
        step(10, 0, false);
        step(100, 0, false);
        assertEquals(.875F, engine.hudVisibility());
        step(100, 0, true);
        assertEquals(.875F, engine.hudVisibility());
        step(320, 0, true);
        assertEquals(1, engine.hudVisibility());
        step(321, 0, false);
        step(500, 0, false);
        assertTrue(engine.shouldHideOriginalBar());
        step(501, 0, false);
        assertFalse(engine.shouldRender());
        assertEquals(34, engine.horizontalOffset());
    }

    @Test
    void ghostLimitAppliesToSlotsAndExpiresOnTheBoundary() {
        for (int slot = 0; slot < 5; slot++) step(10L * slot, slot, true);
        assertEquals(List.of(1, 2, 3), ghosts);
        step(190, 4, true);
        assertEquals(List.of(2, 3), ghosts);
        // At age 170 ms the smoothed alpha has already crossed the .001 draw cutoff.
        step(200, 4, true);
        assertEquals(List.of(3), ghosts);
        step(210, 4, true);
        assertTrue(ghosts.isEmpty());
        step(220, 4, true);
        assertTrue(ghosts.isEmpty());
        step(221, 5, true);
        engine.resetTransientState();
        ghosts.clear();
        engine.draw(this);
        assertTrue(ghosts.isEmpty());
        assertThrows(IllegalArgumentException.class, () -> step(222, 5, true));
    }

    @Test
    void cooldownShineTracksHiddenDuplicateSlotsAndDoesNotBorrowNextFrame() {
        cooldowns[4] = .5F;
        step(0, 0, true);
        cooldowns[4] = 0;
        step(15, 0, true);
        assertFalse(effects.contains(Effect.SHINE));
        SelectionSignal wheel = new SelectionSignal(SelectionSource.WHEEL, 0, 4, 1, 20);
        engine.update(new HudFrame(1, 20, true, 4, false, 0, 360, wheel, cooldowns));
        cooldowns[4] = 1;
        engine.draw(this);
        assertTrue(effects.contains(Effect.SHINE));
        assertFalse(effects.contains(Effect.COOLDOWN));
        step(335, 4, true);
        assertFalse(effects.contains(Effect.SHINE));
        assertTrue(effects.contains(Effect.COOLDOWN));
        cooldowns[6] = Float.NaN;
        assertThrows(IllegalArgumentException.class, () -> step(336, 5, true));
    }

    private void step(long time, int slot, boolean visible) {
        ghosts.clear();
        effects.clear();
        engine.update(new HudFrame(1, time, visible, slot, false, 0, 360, null, cooldowns));
        engine.draw(this);
    }

    public void card(int layer, int slot, Part part, int kind, float x, float y, float scale, float alpha, int color) {}
    public void arrow(int layer, int direction, float x, float y, int color) {}
    public void info(int layer, float x, float y, float scale, float opacity) {}

    public void rect(int layer, Effect effect, float x, float y, float w, float h, float angle, int color) {
        effects.add(effect);
    }

    public void afterimage(int layer, int index, float x, float y, float scale, int color) {
        ghosts.add(index);
    }
}
