package miku.united_as_one.genesis.client.spellhud.nativebridge;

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
        for (var method : NativeSpellCardEffectBackend.class.getDeclaredMethods()) {
            require(!Modifier.isNative(method.getModifiers()), "backend must not declare native entrypoints");
        }
        var backend = new NativeSpellCardEffectBackend(true);
        configure(backend, 0);
        require(inspect(frame(backend, 0, 1000, 0, false, 0, SelectionSignal.NONE)).cards.isEmpty(), "empty book");
        configure(backend, 1);
        require(inspect(frame(backend, 1, 1000, 0, false, 0, SelectionSignal.NONE)).cards.size() == 1, "one actual card");

        configure(backend, 100);
        Stats collapsed = inspect(frame(backend, 100, 1000, 0, false, 0, SelectionSignal.NONE));
        require(collapsed.cards.equals(Set.of(98, 99, 0, 1, 2)), "both sides contain two cards; frame is not a card");
        require(collapsed.frames == 1, "selected border is drawn separately");
        Stats scroll = inspect(frame(backend, 100, 1050, 1, false, 0,
                new SelectionSignal(SelectionSource.SCROLL, 0, 1, 1, 1050)));
        require(scroll.cards.size() > 5, "Alt scroll expands");
        require(scroll.maxY > 12, "expanded cards separate vertically");
        require(scroll.ghosts > 0, "selection emits afterimage");
        require(inspect(frame(backend, 100, 1900, 1, false, 0, SelectionSignal.NONE)).cards.size() == 5,
                "Alt deck contracts after idle");

        configure(backend, 100);
        frame(backend, 100, 2000, 0, false, 0, SelectionSignal.NONE);
        Stats wheel = inspect(frame(backend, 100, 2050, 4, false, 0,
                new SelectionSignal(SelectionSource.WHEEL, 0, 4, 1, 2050)));
        require(wheel.maxY <= 12.001f && wheel.arrows > 0, "R keeps collapsed deck and inserts horizontally");

        configure(backend, 10);
        frame(backend, 10, 2100, 0, false, 0, SelectionSignal.NONE);
        Stats orderedWheel = inspect(frame(backend, 10, 2110, 4, false, 0,
                new SelectionSignal(SelectionSource.WHEEL, 0, 4, 1, 2110)));
        require(orderedWheel.cardOrder.equals(List.of(1, 2, 8, 9, 0, 4)),
                "R draws background cards, retiring card, then inserted card");

        configure(backend, 10);
        frame(backend, 10, 2150, 0, false, 0, SelectionSignal.NONE);
        Stats skewedWheel = inspect(frame(backend, 10, 2159, 4, false, 0,
                new SelectionSignal(SelectionSource.WHEEL, 0, 4, 1, 2160)));
        require(skewedWheel.arrows > 0 && skewedWheel.maxY <= 12.001f,
                "a 1 ms input/render clock skew retains the R insertion animation");

        configure(backend, 10);
        frame(backend, 10, 2200, 0, false, 0, SelectionSignal.NONE);
        Stats orderedScroll = inspect(frame(backend, 10, 2210, 1, false, 0,
                new SelectionSignal(SelectionSource.SCROLL, 0, 1, 1, 2210)));
        require(orderedScroll.cardOrder.equals(List.of(6, 5, 7, 4, 8, 3, 9, 2, 0, 1)),
                "Alt scroll preserves the reference deck's lower-then-upper layering");
        configure(backend, 100);
        Stats castStart = inspect(frame(backend, 100, 3000, 4, true, .5f, SelectionSignal.NONE));
        Stats casting = inspect(frame(backend, 100, 3160, 4, true, 1, SelectionSignal.NONE));
        require(casting.rectKinds[4] > 0 && casting.rectKinds[5] > 0, "casting has mist and sparks");
        Stats complete = inspect(frame(backend, 100, 3180, 4, false, 0, SelectionSignal.NONE));
        require(complete.rectKinds[6] == 4, "completion emits four square-wave sides");
        require(complete.rectKinds[4] > 0, "completion burst particles");
        configure(backend, 100);
        frame(backend, 100, 4000, 4, true, .4f, SelectionSignal.NONE);
        Stats cancelled = inspect(frame(backend, 100, 4050, 4, false, 0, SelectionSignal.NONE));
        require(cancelled.rectKinds[6] == 0 && cancelled.rectKinds[4] > 0,
                "cancel drifts without completion ripple");
        Stats expired = inspect(frame(backend, 100, 4311, 4, false, 0, SelectionSignal.NONE));
        require(expired.rectKinds[4] == 0 && expired.rectKinds[5] == 0, "cancel particles expire");
        float[] cooldowns = new float[100];
        cooldowns[4] = .5f;
        backend.frame(new NativeFrameInput(1, 5000, true, 4, false, 0, 360, SelectionSignal.NONE, cooldowns));
        require(inspect(frame(backend, 100, 5020, 4, false, 0, SelectionSignal.NONE)).rectKinds[3] > 0,
                "cooldown ready shines");

        backend.frame(new NativeFrameInput(1, 6000, false, 4, false, 0, 360, SelectionSignal.NONE, new float[100]));
        NativeFrameResult hidden = backend.frame(new NativeFrameInput(1, 6200, false, 4, false, 0, 360,
                SelectionSignal.NONE, new float[100]));
        require(hidden.hudVisibility() == 0 && !hidden.hideOriginalBar(), "X hides replacement and restores original bar");
        rejects(() -> backend.frame(new NativeFrameInput(2, 6500, true, 0, false, 0, 360,
                SelectionSignal.NONE, new float[100])));
        rejects(() -> backend.frame(new NativeFrameInput(1, 6500, true, 0, false, 0, 360,
                SelectionSignal.NONE, new float[1])));
        backend.configureSpellBook(new NativeSpellBookInput(2, List.of(
                new NativeSpellBookInput.CardDefinition("same_spell", 0xffaaccff, 0),
                new NativeSpellBookInput.CardDefinition("same_spell", 0xffaaccff, 1))));
        backend.frame(new NativeFrameInput(2, 7000, true, 0, false, 0, 360,
                SelectionSignal.NONE, new float[2]));
        require(inspect(backend.frame(new NativeFrameInput(2, 7230, true, 0, false, 0, 360,
                SelectionSignal.NONE, new float[2]))).cards.size() == 2,
                "duplicate spell IDs remain separate selectable slots");
        System.out.println("Full pure Java GUI backend: PASS (no DLL; 0/1/100 cards, Alt/R, cooldown, casting, X)");
    }

    private static void configure(NativeSpellCardEffectBackend backend, int count) {
        List<NativeSpellBookInput.CardDefinition> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) cards.add(new NativeSpellBookInput.CardDefinition("spell_" + i, 0xffaaccff, i % 2));
        backend.configureSpellBook(new NativeSpellBookInput(1, cards));
    }

    private static NativeFrameResult frame(NativeSpellCardEffectBackend backend, int count,
            long now, int selected, boolean casting, float progress, SelectionSignal signal) {
        return backend.frame(new NativeFrameInput(1, now, true, selected, casting, progress, 360, signal, new float[count]));
    }

    private static Stats inspect(NativeFrameResult result) {
        Stats stats = new Stats();
        NativeCommandCursor cursor = result.cursor();
        while (cursor.hasNext()) {
            int type = cursor.nextType();
            if (type == NativeEffectProtocol.CARD) {
                int index = cursor.readInt();
                int flags = cursor.readUnsignedByte();
                cursor.readUnsignedByte();
                cursor.readFloat();
                float y = cursor.readFloat();
                if ((flags & 2) == 0) {
                    stats.cards.add(index);
                    stats.cardOrder.add(index);
                    stats.maxY = Math.max(stats.maxY, Math.abs(y));
                }
                else stats.frames++;
            } else if (type == NativeEffectProtocol.RECT) stats.rectKinds[cursor.readUnsignedByte()]++;
            else if (type == NativeEffectProtocol.ARROW) stats.arrows++;
            else if (type == NativeEffectProtocol.AFTERIMAGE) stats.ghosts++;
            cursor.skipRemaining();
            cursor.finishCommand();
        }
        cursor.requireEnd();
        return stats;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static void rejects(Runnable call) {
        try { call.run(); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("malformed frame accepted");
    }
    private static final class Stats {
        final Set<Integer> cards = new HashSet<>();
        final List<Integer> cardOrder = new ArrayList<>();
        final int[] rectKinds = new int[7];
        int frames, arrows, ghosts;
        float maxY;
    }
}
