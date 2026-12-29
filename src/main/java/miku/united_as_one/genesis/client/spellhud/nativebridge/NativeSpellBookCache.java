package miku.united_as_one.genesis.client.spellhud.nativebridge;

import java.util.List;

/** Exact spell-definition cache; cooldown changes deliberately do not reach this class. */
public final class NativeSpellBookCache {
    private List<NativeSpellBookInput.CardDefinition> definitions = List.of();
    private int generation;
    private boolean initialized;

    /** Returns a configuration message only when the immutable definition list changed. */
    public NativeSpellBookInput update(List<NativeSpellBookInput.CardDefinition> current) {
        List<NativeSpellBookInput.CardDefinition> copy = List.copyOf(current);
        if (initialized && definitions.equals(copy)) return null;
        if (generation == Integer.MAX_VALUE) generation = 0;
        generation++;
        definitions = copy;
        initialized = true;
        return new NativeSpellBookInput(generation, definitions);
    }

    public int generation() {
        if (!initialized) throw new IllegalStateException("spell book is not configured");
        return generation;
    }

    public void clear() {
        definitions = List.of();
        generation = 0;
        initialized = false;
    }
}
