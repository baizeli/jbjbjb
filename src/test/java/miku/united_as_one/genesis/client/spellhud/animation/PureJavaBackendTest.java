package miku.united_as_one.genesis.client.spellhud.animation;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState.SelectionSignal;
import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState.SelectionSource;

/** Runs the actual GUI backend on a plain JDK without Minecraft or a native library. */
public final class PureJavaBackendTest {
    public static void main(String[] args) {
        for (var method : SpellCardEngine.class.getDeclaredMethods()) {
            require(!Modifier.isNative(method.getModifiers()), "backend must not declare native entrypoints");
        }
        var backend = new SpellCardEngine(true);
        configure(backend, 0);
        require(frame(backend, 0, 1000, 0, false, 0, SelectionSignal.NONE).cards.isEmpty(), "empty book");
        configure(backend, 1);
        require(frame(backend, 1, 1000, 0, false, 0, SelectionSignal.NONE).cards.size() == 1, "one actual card");

        configure(backend, 100);
        Stats collapsed = frame(backend, 100, 1000, 0, false, 0, SelectionSignal.NONE);
        require(collapsed.cards.equals(Set.of(98, 99, 0, 1, 2)), "both sides contain two cards; frame is not a card");
        require(collapsed.frames == 1, "selected border is drawn separately");
        Stats scroll = frame(backend, 100, 1050, 1, false, 0,
                new SelectionSignal(SelectionSource.SCROLL, 0, 1, 1, 1050));
        require(scroll.cards.size() > 5, "Alt scroll expands");
        require(scroll.maxY > 12, "expanded cards separate vertically");
        require(scroll.ghosts > 0, "selection emits afterimage");
        require(frame(backend, 100, 1900, 1, false, 0, SelectionSignal.NONE).cards.size() == 5,
                "Alt deck contracts after idle");

        configure(backend, 100);
        frame(backend, 100, 2000, 0, false, 0, SelectionSignal.NONE);
        Stats wheel = frame(backend, 100, 2050, 4, false, 0,
                new SelectionSignal(SelectionSource.WHEEL, 0, 4, 1, 2050));
        require(wheel.maxY <= 12.001f && wheel.arrows > 0, "R keeps collapsed deck and inserts horizontally");

        configure(backend, 10);
        frame(backend, 10, 2100, 0, false, 0, SelectionSignal.NONE);
        Stats orderedWheel = frame(backend, 10, 2110, 4, false, 0,
                new SelectionSignal(SelectionSource.WHEEL, 0, 4, 1, 2110));
        require(orderedWheel.cardOrder.equals(List.of(1, 2, 8, 9, 0, 4)),
                "R draws background cards, retiring card, then inserted card");

        configure(backend, 10);
        frame(backend, 10, 2150, 0, false, 0, SelectionSignal.NONE);
        Stats skewedWheel = frame(backend, 10, 2159, 4, false, 0,
                new SelectionSignal(SelectionSource.WHEEL, 0, 4, 1, 2160));
        require(skewedWheel.arrows > 0 && skewedWheel.maxY <= 12.001f,
                "a 1 ms input/render clock skew retains the R insertion animation");

        configure(backend, 10);
        frame(backend, 10, 2200, 0, false, 0, SelectionSignal.NONE);
        Stats orderedScroll = frame(backend, 10, 2210, 1, false, 0,
                new SelectionSignal(SelectionSource.SCROLL, 0, 1, 1, 2210));
        require(orderedScroll.cardOrder.equals(List.of(6, 5, 7, 4, 8, 3, 9, 2, 0, 1)),
                "Alt scroll preserves the reference deck's lower-then-upper layering");
        configure(backend, 100);
        frame(backend, 100, 3000, 4, true, .5f, SelectionSignal.NONE);
        Stats casting = frame(backend, 100, 3160, 4, true, 1, SelectionSignal.NONE);
        require(casting.rectKinds[4] > 0 && casting.rectKinds[5] > 0, "casting has mist and sparks");
        Stats complete = frame(backend, 100, 3180, 4, false, 0, SelectionSignal.NONE);
        require(complete.rectKinds[6] == 4, "completion emits four square-wave sides");
        require(complete.rectKinds[4] > 0, "completion burst particles");
        configure(backend, 100);
        frame(backend, 100, 4000, 4, true, .4f, SelectionSignal.NONE);
        Stats cancelled = frame(backend, 100, 4050, 4, false, 0, SelectionSignal.NONE);
        require(cancelled.rectKinds[6] == 0 && cancelled.rectKinds[4] > 0,
                "cancel drifts without completion ripple");
        Stats expired = frame(backend, 100, 4311, 4, false, 0, SelectionSignal.NONE);
        require(expired.rectKinds[4] == 0 && expired.rectKinds[5] == 0, "cancel particles expire");
        float[] cooldowns = new float[100];
        cooldowns[4] = .5f;
        render(backend, new HudFrame(1, 5000, true, 4, false, 0, 360, SelectionSignal.NONE, cooldowns));
        require(frame(backend, 100, 5020, 4, false, 0, SelectionSignal.NONE).rectKinds[3] > 0,
                "cooldown ready shines");

        render(backend, new HudFrame(1, 6000, false, 4, false, 0, 360, SelectionSignal.NONE, new float[100]));
        render(backend, new HudFrame(1, 6200, false, 4, false, 0, 360,
                SelectionSignal.NONE, new float[100]));
        require(backend.hudVisibility() == 0 && !backend.shouldHideOriginalBar(), "X hides replacement and restores original bar");
        rejects(() -> render(backend, new HudFrame(2, 6500, true, 0, false, 0, 360,
                SelectionSignal.NONE, new float[100])));
        rejects(() -> render(backend, new HudFrame(1, 6500, true, 0, false, 0, 360,
                SelectionSignal.NONE, new float[1])));
        backend.configureSpellBook(new SpellBook(2, List.of(
                new SpellBook.CardDefinition("same_spell", 0xffaaccff, 0),
                new SpellBook.CardDefinition("same_spell", 0xffaaccff, 1))));
        render(backend, new HudFrame(2, 7000, true, 0, false, 0, 360,
                SelectionSignal.NONE, new float[2]));
        require(render(backend, new HudFrame(2, 7230, true, 0, false, 0, 360,
                SelectionSignal.NONE, new float[2])).cards.size() == 2,
                "duplicate spell IDs remain separate selectable slots");
        System.out.println("Full pure Java GUI backend: PASS (no DLL; 0/1/100 cards, Alt/R, cooldown, casting, X)");
    }

    private static void configure(SpellCardEngine backend, int count) {
        List<SpellBook.CardDefinition> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) cards.add(new SpellBook.CardDefinition("spell_" + i, 0xffaaccff, i % 2));
        backend.configureSpellBook(new SpellBook(1, cards));
    }

    private static Stats frame(SpellCardEngine backend, int count,
            long now, int selected, boolean casting, float progress, SelectionSignal signal) {
        return render(backend, new HudFrame(1, now, true, selected, casting, progress, 360, signal, new float[count]));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static void rejects(Runnable call) {
        try { call.run(); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("malformed frame accepted");
    }
    private static Stats render(SpellCardEngine backend, HudFrame input) {
        backend.update(input);
        Stats stats = new Stats();
        backend.draw(stats);
        return stats;
    }

    private static final class Stats implements SpellCardDraw {
        final Set<Integer> cards = new HashSet<>();
        final List<Integer> cardOrder = new ArrayList<>();
        final int[] rectKinds = new int[7];
        int frames, arrows, ghosts;
        float maxY;

        public void card(int layer, int index, Part part, int frame, float x, float y,
                         float scale, float opacity, int color) {
            if (part == Part.BORDER) {
                frames++;
            } else {
                cards.add(index);
                cardOrder.add(index);
                maxY = Math.max(maxY, Math.abs(y));
            }
        }

        public void rect(int layer, Effect effect, float x, float y, float width, float height,
                         float rotation, int color) { rectKinds[effect.ordinal() + 1]++; }

        public void afterimage(int layer, int index, float x, float y, float scale, int color) { ghosts++; }

        public void arrow(int layer, int direction, float x, float y, int color) { arrows++; }

        public void info(int layer, float x, float y, float scale, float opacity) {}
    }
}
