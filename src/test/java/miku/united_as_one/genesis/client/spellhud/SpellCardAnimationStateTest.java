package miku.united_as_one.genesis.client.spellhud;

public final class SpellCardAnimationStateTest {
    public static void main(String[] args) {
        var state = new SpellCardAnimationState();
        state.signalSelection(SpellCardAnimationState.SelectionSource.WHEEL, 1, 4, 6, 1000);
        var signal = state.consumeSelectionSignal(1100);
        if (signal.source() != SpellCardAnimationState.SelectionSource.WHEEL
                || signal.previousIndex() != 1 || signal.selectedIndex() != 4
                || signal.startedAtMillis() != 1000)
            throw new AssertionError("Raw selection event lost fields");
        if (state.consumeSelectionSignal(1101) != SpellCardAnimationState.SelectionSignal.NONE)
            throw new AssertionError("Selection event was replayed");
        state.signalSelection(SpellCardAnimationState.SelectionSource.SCROLL, 0, 5, 6, 2000);
        state.reset();
        if (state.consumeSelectionSignal(2001) != SpellCardAnimationState.SelectionSignal.NONE)
            throw new AssertionError("Selection event survived world reset");
        System.out.println("Raw selection capture test passed");
    }
}
