package miku.united_as_one.genesis.client.spellhud.nativebridge;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import miku.united_as_one.genesis.client.spellhud.nativebridge.PureJavaSpellCardEngine.CardFx;
import miku.united_as_one.genesis.client.spellhud.nativebridge.PureJavaSpellCardEngine.Snapshot;

/**
 * Standalone Java backend. The historical class name keeps ClientSetup and the
 * complete GUI adapters source-compatible; this class never loads a DLL or uses JNI.
 */
public final class NativeSpellCardEffectBackend {
    private final PureJavaSpellCardEngine.Engine engine;
    private List<NativeSpellBookInput.CardDefinition> definitions = List.of();
    private int generation;
    private boolean targetVisible;
    private NativeFrameResult lastFrame;

    public NativeSpellCardEffectBackend(boolean initiallyVisible) {
        targetVisible = initiallyVisible;
        engine = new PureJavaSpellCardEngine.Engine(initiallyVisible);
    }

    public void configureSpellBook(NativeSpellBookInput input) {
        definitions = input.cards();
        generation = input.generation();
        engine.reset();
        lastFrame = null;
    }

    public NativeFrameResult frame(NativeFrameInput input) {
        if (generation == 0 || input.generation() != generation)
            throw new IllegalArgumentException("spell-book generation mismatch");
        float[] cooldowns = input.cooldowns();
        if (cooldowns.length != definitions.size())
            throw new IllegalArgumentException("cooldown count mismatch");
        List<PureJavaSpellCardEngine.Card> cards = new ArrayList<>(definitions.size());
        for (int i = 0; i < definitions.size(); i++) {
            var definition = definitions.get(i);
            // The same spell can occupy multiple slots. Each slot owns independent
            // animation identity even when its spell ID is identical.
            cards.add(new PureJavaSpellCardEngine.Card(i + ":" + definition.spellId(),
                    definition.color(), cooldowns[i]));
        }
        var signal = input.selectionSignal();
        var javaSignal = new PureJavaSpellCardEngine.SelectionSignal(
                PureJavaSpellCardEngine.SelectionSource.valueOf(signal.source().name()),
                signal.previousIndex(), signal.selectedIndex(), signal.direction(), signal.startedAtMillis());
        Snapshot snapshot = engine.update(new PureJavaSpellCardEngine.Frame(input.nowMillis(),
                input.targetVisible(), input.selectedIndex(), input.casting(), input.castProgress(),
                input.viewportHeight(), javaSignal, cards));
        int selected = cards.isEmpty() ? 0 : Math.max(0, Math.min(cards.size() - 1, input.selectedIndex()));
        targetVisible = input.targetVisible();
        lastFrame = new NativeFrameResult(generation, snapshot.visibility(), snapshot.horizontalOffset(),
                snapshot.hideOriginalBar(), commands(snapshot, selected, input.viewportHeight()));
        return lastFrame;
    }

    public void setTargetVisible(boolean visible, long nowMillis) { targetVisible = visible; }

    public boolean shouldRender(long nowMillis) {
        return targetVisible || lastFrame != null && lastFrame.hudVisibility() > .0001f;
    }

    public boolean shouldHideOriginalBar(long nowMillis) {
        return targetVisible || lastFrame != null && lastFrame.hideOriginalBar();
    }

    public void resetTransientState() {
        engine.reset();
        lastFrame = null;
    }

    private byte[] commands(Snapshot snapshot, int selected, int viewportHeight) {
        CommandWriter out = new CommandWriter();
        List<CardFx> cards = snapshot.cards();
        if (cards.isEmpty()) return out.finish();
        CardFx chosen = cards.get(selected);
        boolean selectedVisible = visible(chosen, viewportHeight);
        if (selectedVisible) {
            out.rect(18, 2, chosen.horizontalOffset() + 11, chosen.verticalOffset() + 11,
                    28 * chosen.scale(), 28 * chosen.scale(), 0, withAlpha(chosen.color(), 50 * snapshot.visibility()));
            out.rect(19, 2, chosen.horizontalOffset() + 11, chosen.verticalOffset() + 11,
                    24 * chosen.scale(), 24 * chosen.scale(), 0, withAlpha(chosen.color(), 72 * snapshot.visibility()));
        }
        for (var ghost : snapshot.afterimages()) {
            if (ghost.sourceIndex() < 0 || ghost.sourceIndex() >= cards.size()) continue;
            float alpha = ghost.alpha() * snapshot.visibility() * .62f;
            if (alpha > .001f) out.afterimage(20, ghost.sourceIndex(), -15 * ghost.progress(),
                    5.25f * ghost.progress(), 1.10f + .16f * ghost.progress(), withAlpha(ghost.color(), 255 * alpha));
        }

        if (snapshot.transitionActive()
                && snapshot.transitionSource() == PureJavaSpellCardEngine.SelectionSource.WHEEL) {
            int old = Math.max(0, Math.min(cards.size() - 1, snapshot.previousIndex()));
            for (int index = 0; index < cards.size(); index++) {
                if (index != selected && index != old && visible(cards.get(index), viewportHeight))
                    out.card(30, index, 0, definitions.get(index).frameKind(), cards.get(index), 1, 1);
            }
            if (old != selected && visible(cards.get(old), viewportHeight))
                out.card(30, old, 0, definitions.get(old).frameKind(), cards.get(old), 1, 1);
        } else {
            int maximumDistance = cards.size() / 2;
            for (int distance = maximumDistance; distance >= 1; distance--) {
                int lower = Math.floorMod(selected + distance, cards.size());
                int upper = Math.floorMod(selected - distance, cards.size());
                if (visible(cards.get(lower), viewportHeight))
                    out.card(30, lower, 0, definitions.get(lower).frameKind(), cards.get(lower), 1, 1);
                if (upper != lower && visible(cards.get(upper), viewportHeight))
                    out.card(30, upper, 0, definitions.get(upper).frameKind(), cards.get(upper), 1, 1);
            }
        }
        if (!selectedVisible) return out.finish();

        out.card(35, selected, 1, definitions.get(selected).frameKind(), chosen, 1, 1);
        out.card(40, selected, 2, definitions.get(selected).frameKind(), chosen,
                snapshot.castFrameScale(), snapshot.castFrameAlpha());
        if (chosen.cooldown() > 0) {
            float height = 16 * chosen.cooldown();
            out.rect(45, 1, chosen.horizontalOffset() + 11,
                    chosen.verticalOffset() + (19 - height * .5f - 11) * chosen.scale() + 11,
                    16 * chosen.scale(), height * chosen.scale(), 0, 0xa6000000);
        }
        if (chosen.shineAlpha() > .001f) {
            float center = -5 + chosen.shineProgress() * 26;
            for (int strip = 0; strip < 8; strip++) {
                float local = center + (strip - 3.5f) * 2;
                if (local < -2 || local > 24) continue;
                out.rect(46, 3, chosen.horizontalOffset() + 11 + (local - 11) * chosen.scale(),
                        chosen.verticalOffset() + 11, 1.2f * chosen.scale(), 20 * chosen.scale(), -35,
                        withAlpha(chosen.color(), 210 * chosen.shineAlpha() * chosen.opacity()));
            }
        }
        for (var particle : snapshot.castParticles()) {
            boolean spark = particle.kind() == 1;
            float size = particle.size() * chosen.scale();
            out.rect(50, spark ? 5 : 4,
                    chosen.horizontalOffset() + 11 + particle.x() * chosen.scale(),
                    chosen.verticalOffset() + 11 + particle.y() * chosen.scale(),
                    2 * size, spark ? 2 * size : 1.4f * size, particle.rotationDegrees(),
                    withAlpha(spark ? 0xffffffff : chosen.color(), (spark ? 255 : 190) * particle.alpha()));
        }
        if (snapshot.castBurstAlpha() > .001f) {
            float radius = (13 + 7 * snapshot.castBurstProgress()) * chosen.scale();
            float x = chosen.horizontalOffset() + 11, y = chosen.verticalOffset() + 11;
            float thickness = 1.5f * chosen.scale();
            int color = withAlpha(chosen.color(), 220 * snapshot.castBurstAlpha() * chosen.opacity());
            out.rect(52, 6, x, y - radius, radius * 2, thickness, 0, color);
            out.rect(52, 6, x + radius, y, thickness, radius * 2, 0, color);
            out.rect(52, 6, x, y + radius, radius * 2, thickness, 0, color);
            out.rect(52, 6, x - radius, y, thickness, radius * 2, 0, color);
        }
        int direction = chosen.horizontalOffset() > .01f ? 1 : chosen.horizontalOffset() < -.01f ? -1 : 0;
        if (direction != 0) out.arrow(55, direction, chosen.horizontalOffset(), chosen.verticalOffset() + 7,
                withAlpha(chosen.color(), 230 * chosen.opacity()));
        out.info(60, -13, -4, .72f, chosen.opacity());
        return out.finish();
    }

    private static boolean visible(CardFx card, int viewportHeight) {
        float screenY = viewportHeight * .5f - 11 + card.verticalOffset();
        return card.opacity() > .001f && screenY + 22 >= 0 && screenY <= viewportHeight;
    }

    private static int withAlpha(int color, float alpha) {
        return Math.max(0, Math.min(255, Math.round(alpha))) << 24 | color & 0xffffff;
    }

    /** Local drawing format only: no serialization crosses a JNI boundary. */
    private static final class CommandWriter {
        private final ByteBuffer buffer = ByteBuffer.allocate(8192).order(ByteOrder.BIG_ENDIAN);
        private int count;

        CommandWriter() { buffer.putInt(0); }

        void header(int type, int layer, int length) {
            if (++count > NativeEffectProtocol.MAX_COMMANDS) throw new IllegalStateException("draw command budget exceeded");
            buffer.put((byte) type).putShort((short) layer).putShort((short) length);
        }

        void card(int layer, int index, int flags, int frameKind, CardFx card, float scale, float alpha) {
            header(NativeEffectProtocol.CARD, layer, 26);
            buffer.putInt(index).put((byte) flags).put((byte) frameKind)
                    .putFloat(card.horizontalOffset()).putFloat(card.verticalOffset())
                    .putFloat(card.scale() * scale).putFloat(card.opacity() * alpha).putInt(card.color());
        }

        void rect(int layer, int kind, float x, float y, float width, float height, float rotation, int color) {
            header(NativeEffectProtocol.RECT, layer, 25);
            buffer.put((byte) kind).putFloat(x).putFloat(y).putFloat(width).putFloat(height).putFloat(rotation).putInt(color);
        }

        void afterimage(int layer, int index, float x, float y, float scale, int color) {
            header(NativeEffectProtocol.AFTERIMAGE, layer, 20);
            buffer.putInt(index).putFloat(x).putFloat(y).putFloat(scale).putInt(color);
        }

        void arrow(int layer, int direction, float x, float y, int color) {
            header(NativeEffectProtocol.ARROW, layer, 13);
            buffer.put((byte) direction).putFloat(x).putFloat(y).putInt(color);
        }

        void info(int layer, float x, float y, float scale, float alpha) {
            header(NativeEffectProtocol.INFO_ANCHOR, layer, 16);
            buffer.putFloat(x).putFloat(y).putFloat(scale).putFloat(alpha);
        }

        byte[] finish() {
            buffer.putInt(0, count).putInt(NativeEffectProtocol.END_MARKER);
            byte[] result = new byte[buffer.position()];
            buffer.flip().get(result);
            return result;
        }
    }
}
