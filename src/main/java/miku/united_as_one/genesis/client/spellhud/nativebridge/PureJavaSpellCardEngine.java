package miku.united_as_one.genesis.client.spellhud.nativebridge;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Complete Java animation reference used by the full GUI build; no native library is loaded. */
public final class PureJavaSpellCardEngine {
    private static final long ENTER_MS = 220L;
    private static final long EXIT_MS = 180L;
    private static final long BURST_MS = 220L;
    private static final long SHINE_MS = 320L;
    private static final long AFTERIMAGE_MS = 180L;
    private static final long CAST_ENTER_MS = 150L;
    private static final long CAST_CANCEL_MS = 260L;
    private static final long WHEEL_INSERT_MS = 300L;
    private static final long SCROLL_SHIFT_MS = 180L;
    private static final long SPREAD_HOLD_MS = 620L;
    private static final long SPREAD_CLOSE_MS = 180L;
    private static final long SELECTION_CLOCK_SKEW_MS = 50L;

    public enum SelectionSource { UNKNOWN, SCROLL, WHEEL }

    public record SelectionSignal(SelectionSource source, int previousIndex,
                                  int selectedIndex, int direction, long startedAtMillis) {
        public static final SelectionSignal NONE = new SelectionSignal(
                SelectionSource.UNKNOWN, Integer.MIN_VALUE, Integer.MIN_VALUE,
                0, Long.MIN_VALUE);
    }

    public record Frame(long nowMillis, boolean visible, int selectedIndex,
                        boolean casting, float castProgress, int viewportHeight,
                        SelectionSignal selectionSignal, List<Card> cards) {
        public Frame(long nowMillis, boolean visible, int selectedIndex,
                     boolean casting, float castProgress, List<Card> cards) {
            this(nowMillis, visible, selectedIndex, casting, castProgress,
                    360, SelectionSignal.NONE, cards);
        }

        public Frame {
            viewportHeight = Math.max(1, viewportHeight);
            selectionSignal = selectionSignal == null ? SelectionSignal.NONE : selectionSignal;
            cards = cards == null ? List.of() : List.copyOf(cards);
        }
    }

    public record Card(String id, int color, float cooldown) {
    }

    public record CardFx(String id, int color, float cooldown, float shineProgress,
                         float shineAlpha, float relativePosition, float verticalOffset,
                         float horizontalOffset, float scale, float opacity,
                         float selectionEmphasis) {
    }

    public record Afterimage(String id, int color, int sourceIndex,
                             float progress, float alpha) {
    }

    /** Position is relative to the selected card center. Kind 0 is mist, 1 is spark. */
    public record CastParticle(int kind, float x, float y, float size,
                               float alpha, float rotationDegrees) {
    }

    public record Snapshot(float visibility, float horizontalOffset,
                           boolean hideOriginalBar, float castProgress,
                           float castRotationDegrees, float castBurstProgress,
                           float castBurstAlpha, int selectedColor,
                           float castFrameScale, float castFrameAlpha,
                           List<CardFx> cards, List<CastParticle> castParticles,
                           List<Afterimage> afterimages,
                           SelectionSource transitionSource, int previousIndex,
                           boolean transitionActive) {
    }

    public static final class Engine {
        private boolean targetVisible;
        private boolean wasCasting;
        private float visibilityFrom;
        private float visibilityTo;
        private float maximumCast;
        private float lastCastProgress;
        private long visibilityStartedAt;
        private long burstStartedAt = Long.MIN_VALUE;
        private long castStartedAt = Long.MIN_VALUE;
        private long cancelStartedAt = Long.MIN_VALUE;
        private String selectedId;
        private int selectedIndex = -1;
        private int selectedColor = 0xFFC99CFF;
        private int previousIndex = -1;
        private SelectionSource transitionSource = SelectionSource.UNKNOWN;
        private int transitionDirection = 1;
        private float verticalOffsetStart;
        private long selectionTransitionStarted = Long.MIN_VALUE;
        private long lastScrollChanged = Long.MIN_VALUE;
        private final Map<String, Cooldown> cooldowns = new HashMap<>();
        private final ArrayDeque<Ghost> ghosts = new ArrayDeque<>();

        public Engine(boolean visible) {
            targetVisible = visible;
            visibilityFrom = visible ? 1.0F : 0.0F;
            visibilityTo = visibilityFrom;
        }

        public Snapshot update(Frame raw) {
            long now = raw.nowMillis();
            List<Card> cards = sanitizeCards(raw.cards());
            int selected = cards.isEmpty() ? 0
                    : Math.max(0, Math.min(cards.size() - 1, raw.selectedIndex()));
            float cast = clamp(raw.castProgress());

            if (raw.visible() != targetVisible) {
                visibilityFrom = visibility(now);
                visibilityTo = raw.visible() ? 1.0F : 0.0F;
                targetVisible = raw.visible();
                visibilityStartedAt = now;
            }
            if (raw.casting()) {
                if (!wasCasting) castStartedAt = now;
                cancelStartedAt = Long.MIN_VALUE;
                lastCastProgress = cast;
                maximumCast = wasCasting ? Math.max(maximumCast, cast) : cast;
            }
            else if (wasCasting) {
                if (maximumCast >= 0.98F) {
                    burstStartedAt = now;
                    cancelStartedAt = Long.MIN_VALUE;
                } else {
                    cancelStartedAt = now;
                    burstStartedAt = Long.MIN_VALUE;
                }
                maximumCast = 0.0F;
            }
            wasCasting = raw.casting();

            updateSelection(cards, selected, raw.selectionSignal(), now);
            ghosts.removeIf(ghost -> now - ghost.startedAt >= AFTERIMAGE_MS);
            Set<String> live = new HashSet<>();
            for (Card card : cards) live.add(card.id());
            cooldowns.keySet().removeIf(id -> !live.contains(id));

            float visible = visibility(now);
            float burstProgress = progress(burstStartedAt, now, BURST_MS);
            float burstAlpha = burstStartedAt == Long.MIN_VALUE || burstProgress >= 1.0F
                    ? 0.0F : 1.0F - smoother(burstProgress);
            if (burstProgress >= 1.0F) burstStartedAt = Long.MIN_VALUE;

            long castElapsed = raw.casting() && castStartedAt != Long.MIN_VALUE
                    ? Math.max(0L, now - castStartedAt) : 0L;
            float entrance = raw.casting()
                    ? smoother(progress(castStartedAt, now, CAST_ENTER_MS)) : 0.0F;
            float pulse = 0.5F + 0.5F * (float) Math.sin(castElapsed * 0.012F);
            float frameScale = raw.casting()
                    ? 1.0F + entrance * (0.045F + pulse * 0.018F) : 1.0F;
            float frameAlpha = raw.casting() ? 1.0F - entrance * 0.72F : 1.0F;
            if (!raw.casting() && cancelStartedAt != Long.MIN_VALUE) {
                float cancelled = progress(cancelStartedAt, now, CAST_CANCEL_MS);
                frameScale = lerp(cancelled, 1.045F, 1.0F);
                frameAlpha = lerp(cancelled, 0.28F, 1.0F);
                if (cancelled >= 1.0F) cancelStartedAt = Long.MIN_VALUE;
            }
            List<CastParticle> particles = castParticles(raw.casting(), cast,
                    now, burstProgress);

            boolean transitionActive = previousIndex >= 0
                    && selectionTransitionStarted != Long.MIN_VALUE
                    && now - selectionTransitionStarted < selectionDuration();
            float spread = spread(now);
            float scrollOffset = currentVerticalOffset(now);

            List<CardFx> effects = new ArrayList<>(cards.size());
            for (int index = 0; index < cards.size(); index++) {
                Card card = cards.get(index);
                Cooldown state = cooldowns.computeIfAbsent(card.id(),
                        ignored -> new Cooldown(card.cooldown(), Long.MIN_VALUE));
                if (state.previous > 0.0F && card.cooldown() <= 0.0F) state.shine = now;
                state.previous = card.cooldown();
                float shineProgress = progress(state.shine, now, SHINE_MS);
                float shineAlpha = state.shine == Long.MIN_VALUE || shineProgress >= 1.0F
                        ? 0.0F : 1.0F - smoother(shineProgress);
                boolean chosen = index == selected;
                float relative = signedDistance(index, selected, cards.size());
                float vertical = collapsedY(relative);
                float horizontal = 0.0F;
                float scale = 1.0F;
                float opacity = collapsedOpacity(relative);
                float emphasis = 0.0F;
                if (transitionActive && transitionSource == SelectionSource.WHEEL) {
                    int old = Math.max(0, Math.min(cards.size() - 1, previousIndex));
                    float rawProgress = progress(selectionTransitionStarted, now, WHEEL_INSERT_MS);
                    float transitionProgress = smoother(rawProgress);
                    if (index == old) {
                        float oldRelative = signedDistance(old, selected, cards.size());
                        relative = lerp(transitionProgress, 0.0F, oldRelative);
                        vertical = lerp(transitionProgress, 0.0F, collapsedY(oldRelative));
                        horizontal = -(float) Math.sin(transitionProgress * Math.PI) * 8.0F;
                        opacity = lerp(transitionProgress, 1.0F,
                                collapsedOpacity(oldRelative));
                    } else if (chosen) {
                        float incoming = signedDistance(selected, old, cards.size());
                        float pull = smoother(rawProgress / 0.38F);
                        float insert = smoother((rawProgress - 0.38F) / 0.62F);
                        float pulledX = lerp(pull, -6.0F, 16.0F);
                        float pulledY = lerp(pull, collapsedY(incoming),
                                transitionDirection * 4.0F);
                        relative = lerp(insert, incoming, 0.0F);
                        vertical = lerp(insert, pulledY, 0.0F);
                        horizontal = lerp(insert, pulledX, 0.0F);
                        scale = lerp(insert, 0.96F, 1.0F);
                        opacity = 1.0F;
                    } else {
                        float oldRelative = signedDistance(index, old, cards.size());
                        float newRelative = relative;
                        relative = lerp(transitionProgress, oldRelative, newRelative);
                        vertical = lerp(transitionProgress, collapsedY(oldRelative),
                                collapsedY(newRelative));
                        opacity = lerp(transitionProgress, collapsedOpacity(oldRelative),
                                collapsedOpacity(newRelative));
                    }
                } else {
                    relative += scrollOffset;
                    vertical = lerp(spread, collapsedY(relative), relative * 24.0F);
                    opacity = lerp(spread, collapsedOpacity(relative), 1.0F)
                            * lerp(spread, 1.0F,
                            verticalFade(vertical, raw.viewportHeight()));
                    float proximity = 1.0F - clamp(Math.abs(vertical) / 24.0F);
                    emphasis = chosen ? spread * proximity : 0.0F;
                    scale = lerp(emphasis, 1.0F, 1.10F);
                }
                effects.add(new CardFx(card.id(), card.color(), card.cooldown(),
                        shineProgress, shineAlpha, relative, vertical, horizontal,
                        Math.max(scale, 0.1F), clamp(opacity * visible), clamp(emphasis)));
            }

            if (!transitionActive) {
                previousIndex = -1;
                transitionSource = SelectionSource.UNKNOWN;
                verticalOffsetStart = 0.0F;
            }

            List<Afterimage> images = ghosts.stream().map(ghost -> {
                float p = progress(ghost.startedAt, now, AFTERIMAGE_MS);
                return new Afterimage(ghost.id, ghost.color, ghost.index,
                        p, 1.0F - smoother(p));
            }).toList();
            return new Snapshot(visible, (1.0F - visible) * 34.0F,
                    targetVisible || visible > 0.0001F, raw.casting() ? cast : 0.0F,
                    raw.casting() ? (now % 1_400L) * (360.0F / 1_400.0F) : 0.0F,
                    burstProgress, burstAlpha, selectedColor, frameScale, clamp(frameAlpha),
                    List.copyOf(effects), particles, List.copyOf(images),
                    transitionSource, previousIndex, transitionActive);
        }

        public void reset() {
            wasCasting = false;
            maximumCast = 0.0F;
            lastCastProgress = 0.0F;
            burstStartedAt = Long.MIN_VALUE;
            castStartedAt = Long.MIN_VALUE;
            cancelStartedAt = Long.MIN_VALUE;
            selectedId = null;
            selectedIndex = -1;
            previousIndex = -1;
            transitionSource = SelectionSource.UNKNOWN;
            transitionDirection = 1;
            verticalOffsetStart = 0.0F;
            selectionTransitionStarted = Long.MIN_VALUE;
            lastScrollChanged = Long.MIN_VALUE;
            cooldowns.clear();
            ghosts.clear();
        }

        private void updateSelection(List<Card> cards, int selected,
                                     SelectionSignal signal, long now) {
            if (cards.isEmpty()) {
                selectedId = null;
                selectedIndex = -1;
                previousIndex = -1;
                transitionSource = SelectionSource.UNKNOWN;
                selectionTransitionStarted = Long.MIN_VALUE;
                lastScrollChanged = Long.MIN_VALUE;
                verticalOffsetStart = 0.0F;
                ghosts.clear();
                return;
            }
            Card chosen = cards.get(selected);
            if (selectedId != null && !selectedId.equals(chosen.id())) {
                int oldIndex = selectedIndex;
                float retainedOffset = currentVerticalOffset(now);
                long signalStarted = signal.startedAtMillis();
                if (signalStarted > now && signalStarted - now <= SELECTION_CLOCK_SKEW_MS) {
                    signalStarted = now;
                }
                boolean matching = signal.source() != SelectionSource.UNKNOWN
                        && signal.previousIndex() == oldIndex
                        && signal.selectedIndex() == selected
                        && now - signalStarted >= 0L
                        && now - signalStarted <= 1_000L;
                transitionSource = matching ? signal.source() : SelectionSource.UNKNOWN;
                transitionDirection = matching && signal.direction() != 0
                        ? Integer.compare(signal.direction(), 0)
                        : (signedDistance(selected, oldIndex, cards.size()) < 0 ? -1 : 1);
                previousIndex = oldIndex;
                selectionTransitionStarted = now;
                if (transitionSource == SelectionSource.WHEEL) {
                    verticalOffsetStart = 0.0F;
                    lastScrollChanged = Long.MIN_VALUE;
                } else {
                    verticalOffsetStart = retainedOffset
                            + signedDistance(selected, oldIndex, cards.size());
                    lastScrollChanged = now;
                }
                ghosts.addLast(new Ghost(selectedId, selectedColor, oldIndex, now));
                while (ghosts.size() > 3) ghosts.removeFirst();
            }
            selectedId = chosen.id();
            selectedIndex = selected;
            selectedColor = chosen.color();
        }

        private float visibility(long now) {
            if (visibilityFrom == visibilityTo) return visibilityTo;
            long duration = visibilityTo > visibilityFrom ? ENTER_MS : EXIT_MS;
            float p = progress(visibilityStartedAt, now, duration);
            float eased = visibilityTo > visibilityFrom
                    ? 1.0F - (float) Math.pow(1.0F - p, 3.0F) : p * p * p;
            return visibilityFrom + (visibilityTo - visibilityFrom) * eased;
        }

        private long selectionDuration() {
            return transitionSource == SelectionSource.WHEEL
                    ? WHEEL_INSERT_MS : SCROLL_SHIFT_MS;
        }

        private float currentVerticalOffset(long now) {
            if (previousIndex < 0 || transitionSource == SelectionSource.WHEEL
                    || selectionTransitionStarted == Long.MIN_VALUE) return 0.0F;
            return verticalOffsetStart * (1.0F
                    - smoother(progress(selectionTransitionStarted, now, SCROLL_SHIFT_MS)));
        }

        private float spread(long now) {
            if (lastScrollChanged == Long.MIN_VALUE) return 0.0F;
            long idle = now - lastScrollChanged;
            if (idle <= SPREAD_HOLD_MS) return 1.0F;
            return clamp(1.0F - smoother(
                    (idle - SPREAD_HOLD_MS) / (float) SPREAD_CLOSE_MS));
        }

        private List<CastParticle> castParticles(boolean casting, float cast,
                                                 long now, float burstProgress) {
            List<CastParticle> result = new ArrayList<>();
            float seconds = now * 0.001F;
            int salt = selectedId == null ? 0 : selectedId.length() * 37 + selectedColor;
            if (casting) {
                float entrance = smoother(progress(castStartedAt, now, CAST_ENTER_MS));
                int count = Math.max(24, Math.min(44, 24 + Math.round(cast * 20.0F)));
                for (int index = 0; index < count; index++) {
                    boolean spark = index % 4 == 0;
                    float noise = particleNoise(index, salt);
                    float phase = fract(index / (float) count
                            + seconds * (0.16F + cast * 0.20F) + noise * 0.035F);
                    float[] point = squarePoint(phase, 12.5F + (spark ? 0.5F : 1.5F) * noise);
                    float length = Math.max(0.001F,
                            (float) Math.hypot(point[0], point[1]));
                    float flutter = (float) Math.sin(seconds * (2.1F + noise) + index * 1.7F);
                    point[0] += point[0] / length * flutter * (spark ? 0.45F : 1.25F);
                    point[1] += point[1] / length * flutter * (spark ? 0.45F : 1.25F);
                    float wave = 0.72F + 0.28F
                            * (float) Math.sin(seconds * 3.2F + index * 2.3F);
                    float alpha = entrance * (spark ? 0.52F + cast * 0.38F
                            : 0.16F + cast * 0.26F) * wave;
                    result.add(new CastParticle(spark ? 1 : 0, point[0], point[1],
                            spark ? lerp(noise, 0.7F, 1.3F) : lerp(noise, 1.8F, 3.4F),
                            clamp(alpha), fract(phase) * 360.0F));
                }
            } else if (burstStartedAt != Long.MIN_VALUE && burstProgress < 1.0F) {
                float eased = smoother(burstProgress);
                float alpha = 1.0F - smoother(burstProgress);
                for (int index = 0; index < 48; index++) {
                    boolean spark = index % 3 == 0;
                    float noise = particleNoise(index, salt);
                    float angle = (index + noise * 0.72F) * ((float) (Math.PI * 2.0) / 48.0F);
                    float radius = 12.0F + lerp(eased, 4.0F, 31.0F)
                            * (0.72F + noise * 0.42F);
                    float tangent = (noise - 0.5F) * 5.0F * eased;
                    result.add(new CastParticle(spark ? 1 : 0,
                            (float) Math.cos(angle) * radius - (float) Math.sin(angle) * tangent,
                            (float) Math.sin(angle) * radius + (float) Math.cos(angle) * tangent,
                            lerp(burstProgress, spark ? 1.5F : 3.5F, 0.55F),
                            clamp(alpha * (spark ? 0.95F : 0.42F)),
                            angle * 57.2957795F));
                }
            } else if (cancelStartedAt != Long.MIN_VALUE) {
                float cancelled = progress(cancelStartedAt, now, CAST_CANCEL_MS);
                if (cancelled < 1.0F) {
                    int count = Math.max(20, Math.min(36,
                            20 + Math.round(lastCastProgress * 16.0F)));
                    for (int index = 0; index < count; index++) {
                        boolean spark = index % 5 == 0;
                        float noise = particleNoise(index, salt);
                        float phase = fract(index / (float) count
                                + cancelStartedAt * 0.00017F + noise * 0.03F);
                        float[] point = squarePoint(phase, 13.0F + noise);
                        float length = Math.max(0.001F,
                                (float) Math.hypot(point[0], point[1]));
                        float drift = smoother(cancelled) * (7.0F + noise * 8.0F);
                        point[0] += point[0] / length * drift
                                + (noise - 0.5F) * cancelled * 3.0F;
                        point[1] += point[1] / length * drift
                                - cancelled * (2.0F + noise * 3.0F);
                        result.add(new CastParticle(spark ? 1 : 0, point[0], point[1],
                                lerp(cancelled, spark ? 1.1F : 3.0F, 0.55F),
                                clamp((1.0F - smoother(cancelled))
                                        * (spark ? 0.62F : 0.28F)), phase * 360.0F));
                    }
                }
            }
            return List.copyOf(result);
        }
    }

    private static List<Card> sanitizeCards(List<Card> cards) {
        return cards.stream().map(card -> new Card(
                card.id() == null || card.id().isBlank() ? "unknown" : card.id(),
                card.color() | 0xFF000000, clamp(card.cooldown()))).toList();
    }

    private static int signedDistance(int index, int center, int count) {
        if (count <= 0) return 0;
        int distance = index - center;
        int half = count / 2;
        if (distance > half) distance -= count;
        else if (distance < -half) distance += count;
        return distance;
    }

    private static float lerp(float amount, float from, float to) {
        return from + (to - from) * clamp(amount);
    }

    private static float collapsedY(float relative) {
        return Math.max(-2.0F, Math.min(2.0F, relative)) * 6.0F;
    }

    private static float collapsedOpacity(float relative) {
        return Math.abs(relative) <= 2.001F ? 1.0F : 0.0F;
    }

    private static float verticalFade(float offset, int viewportHeight) {
        float halfHeight = Math.max(1.0F, viewportHeight * 0.5F - 11.0F);
        return 1.0F - smoother(Math.abs(offset) / halfHeight);
    }

    private static float particleNoise(int index, int salt) {
        int mixed = index * 127 + salt * 311;
        return fract((float) Math.sin((mixed & 0xFFFF) * 12.9898F)
                * 43758.5453F);
    }

    private static float[] squarePoint(float phase, float radius) {
        float side = fract(phase) * 4.0F;
        float local = fract(side);
        return switch (Math.max(0, Math.min(3, (int) Math.floor(side)))) {
            case 0 -> new float[]{lerp(local, -radius, radius), -radius};
            case 1 -> new float[]{radius, lerp(local, -radius, radius)};
            case 2 -> new float[]{lerp(local, radius, -radius), radius};
            default -> new float[]{-radius, lerp(local, radius, -radius)};
        };
    }

    private static float fract(float value) {
        return value - (float) Math.floor(value);
    }

    private static float progress(long start, long now, long duration) {
        return start == Long.MIN_VALUE ? 1.0F : clamp((now - start) / (float) duration);
    }

    private static float smoother(float value) {
        float v = clamp(value);
        return v * v * v * (v * (v * 6.0F - 15.0F) + 10.0F);
    }

    private static float clamp(float value) {
        if (!Float.isFinite(value)) return 0.0F;
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Cooldown {
        float previous;
        long shine;

        Cooldown(float previous, long shine) {
            this.previous = previous;
            this.shine = shine;
        }
    }

    private record Ghost(String id, int color, int index, long startedAt) {
    }
}
