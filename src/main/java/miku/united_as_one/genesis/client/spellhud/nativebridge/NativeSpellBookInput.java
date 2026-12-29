package miku.united_as_one.genesis.client.spellhud.nativebridge;

import java.util.List;

public record NativeSpellBookInput(int generation, List<CardDefinition> cards) {
    public NativeSpellBookInput {
        if (generation <= 0) throw new IllegalArgumentException("generation must be positive");
        cards = cards == null ? List.of() : List.copyOf(cards);
        if (cards.size() > 100) throw new IllegalArgumentException("at most 100 cards are supported");
        for (CardDefinition card : cards) {
            if (card == null || card.spellId() == null || card.spellId().isBlank())
                throw new IllegalArgumentException("spell id must not be blank");
        }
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
