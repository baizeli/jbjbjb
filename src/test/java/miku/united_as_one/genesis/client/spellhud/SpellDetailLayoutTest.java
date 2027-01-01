package miku.united_as_one.genesis.client.spellhud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpellDetailLayoutTest {
    @Test
    void normalResolutionKeepsTheOriginalAnchor() {
        assertEquals(new SpellDetailLayout(592, 165, .72F),
                SpellDetailLayout.fit(592, 165, .72F, 200, 110, 360, 1));
    }

    @Test
    void detailFitsReferencePixelsAndLeavesHotbarClear() {
        for (int[] screen : new int[][]{{640, 360}, {854, 480}, {960, 540}, {1280, 720}, {1920, 1080}}) {
            for (int gui = 1; gui <= 4; gui++) {
                float scale = SpellCardHudState.referenceScale(gui);
                int w = SpellCardHudState.referenceViewport((screen[0] + gui - 1) / gui, scale);
                int h = SpellCardHudState.referenceViewport((screen[1] + gui - 1) / gui, scale);
                for (int rows : new int[]{9, 11, 18}) {
                    SpellDetailLayout layout = SpellDetailLayout.fit(w - 48, h * .5F - 15,
                            .72F, 320, 10 * rows, h, scale);
                    assertTrue(layout.scale() > 0 && layout.scale() <= .72F);
                    assertTrue(layout.right() - 320 * layout.scale() >= 2.99F);
                    assertTrue(layout.top() >= 2);
                    assertTrue(layout.top() + 10 * rows * layout.scale() < h - Math.min(h / 3F, 60 / scale));
                }
            }
        }
    }

    @Test
    void rendersTickDurationsWithTwoFractionalDigits() {
        assertEquals("0.00", SpellCardDetails.seconds(-1));
        assertEquals("0.05", SpellCardDetails.seconds(1));
        assertEquals("0.10", SpellCardDetails.seconds(2));
        assertEquals("3.95", SpellCardDetails.seconds(79));
        assertEquals("4.00", SpellCardDetails.seconds(80));
    }
}
