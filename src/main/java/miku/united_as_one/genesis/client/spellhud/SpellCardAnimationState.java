package miku.united_as_one.genesis.client.spellhud;

public final class SpellCardAnimationState {
    private static final long SELECTION_EXPIRY_MILLIS = 1_000L;
    private SelectionSignal pending = SelectionSignal.NONE;

    public void signalSelection(SelectionSource source, int previous, int selected, int count, long now) {
        int direction = signedDistance(selected, previous, count) < 0 ? -1 : 1;
        pending = new SelectionSignal(source, previous, selected, direction, now);
    }

    public SelectionSignal consumeSelectionSignal(long now) {
        SelectionSignal signal = pending;
        pending = SelectionSignal.NONE;
        return signal.source() == SelectionSource.UNKNOWN || now - signal.startedAtMillis() > SELECTION_EXPIRY_MILLIS
                ? SelectionSignal.NONE : signal;
    }

    public void reset() {
        pending = SelectionSignal.NONE;
    }

    public static int signedDistance(int index, int center, int count) {
        if (count <= 0) return 0;
        int distance = index - center;
        int half = count / 2;
        if (distance > half) distance -= count;
        else if (distance < -half) distance += count;
        return distance;
    }

    public enum SelectionSource { UNKNOWN, SCROLL, WHEEL }

    public record SelectionSignal(SelectionSource source, int previousIndex,
                                  int selectedIndex, int direction,
                                  long startedAtMillis) {
        public static final SelectionSignal NONE = new SelectionSignal(
                SelectionSource.UNKNOWN, Integer.MIN_VALUE, Integer.MIN_VALUE,
                0, Long.MIN_VALUE);

        public SelectionSignal {
            if (source == null) source = SelectionSource.UNKNOWN;
            direction = Integer.compare(direction, 0);
        }
    }
}
