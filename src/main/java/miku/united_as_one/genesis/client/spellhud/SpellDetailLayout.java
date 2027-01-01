package miku.united_as_one.genesis.client.spellhud;

/** All coordinates except the GUI scale are in reference pixels. */
record SpellDetailLayout(float right, float top, float scale) {
    static SpellDetailLayout fit(float right, float requestedY, float scale, int contentWidth,
                                 int contentHeight, int height, float referenceScale) {
        // Reserve space for the vanilla hotbar and the health/mana rows below the spell stack.
        float bottom = height - Math.min(height / 3F, 60F / referenceScale);
        float w = Math.max(1, right - 3);
        float h = Math.max(1, bottom - 4);
        float fitted = Math.min(scale, Math.min(w / Math.max(1, contentWidth), h / Math.max(1, contentHeight)));
        float y = Math.max(2, Math.min(requestedY, bottom - 2 - contentHeight * fitted));
        return new SpellDetailLayout(Math.max(4, right), y, fitted);
    }
}
