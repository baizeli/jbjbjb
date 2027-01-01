package miku.united_as_one.genesis.client.spellhud.animation;

/** Mutable animation values belong to a slot, including duplicate copies of a spell. */
final class CardSlot {
    final int frameKind;
    final int color;
    final int particleSalt;
    float cooldown;
    long shineStarted = Long.MIN_VALUE;
    float x, y, scale, opacity;

    CardSlot(int index, SpellBook.CardDefinition card) {
        frameKind = card.frameKind();
        color = card.color() | 0xFF000000;
        // Preserve the seed used by the old "index:spell_id" animation identity.
        particleSalt = (card.spellId().length() + (index < 10 ? 2 : 3)) * 37 + color;
    }

    void draw(SpellCardDraw output, int layer, int index, SpellCardDraw.Part part,
              float scaleFactor, float alphaFactor) {
        output.card(layer, index, part, frameKind, x, y, scale * scaleFactor,
                opacity * alphaFactor, color);
    }
}
