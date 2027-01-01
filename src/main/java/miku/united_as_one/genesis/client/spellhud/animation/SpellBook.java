package miku.united_as_one.genesis.client.spellhud.animation;

import java.util.List;

public record SpellBook(int generation, List<CardDefinition> cards) {
    public static final int MAX_CARDS = 100;

    public SpellBook {
        if (generation <= 0) throw new IllegalArgumentException("generation must be positive");
        cards = cards == null ? List.of() : List.copyOf(cards);
        if (cards.size() > MAX_CARDS) throw new IllegalArgumentException("at most 100 cards are supported");
    }

    public record CardDefinition(String spellId, int color, int frameKind) {
        public CardDefinition {
            if (spellId == null || spellId.isBlank())
                throw new IllegalArgumentException("spell id must not be blank");
            if (frameKind < 0 || frameKind > 2)
                throw new IllegalArgumentException("frame kind out of range");
        }
    }
}
