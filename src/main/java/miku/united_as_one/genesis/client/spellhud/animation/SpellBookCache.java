package miku.united_as_one.genesis.client.spellhud.animation;

import java.util.List;

/** Exact spell-definition cache; cooldown changes deliberately do not reach this class. */
public final class SpellBookCache {
    private List<SpellBook.CardDefinition> definitions = List.of();
    private int generation;
    private boolean initialized;

    /** Returns a configuration message only when the immutable definition list changed. */
    public SpellBook update(List<SpellBook.CardDefinition> current) {
        List<SpellBook.CardDefinition> copy = List.copyOf(current);
        if (initialized && definitions.equals(copy)) return null;
        if (generation == Integer.MAX_VALUE) generation = 0;
        generation++;
        definitions = copy;
        initialized = true;
        return new SpellBook(generation, definitions);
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
