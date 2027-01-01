package miku.united_as_one.genesis.client.spellhud.animation;

/** Synchronous draw calls in back-to-front order. Distances use reference GUI pixels. */
public interface SpellCardDraw {
    enum Part { BACKGROUND, SELECTED, BORDER }
    enum Effect { COOLDOWN, GLOW, SHINE, MIST, SPARK, RIPPLE }

    void card(int layer, int index, Part part, int frameKind, float x, float y,
              float scale, float opacity, int color);

    void rect(int layer, Effect effect, float x, float y, float width, float height,
              float rotation, int color);

    void afterimage(int layer, int index, float x, float y, float scale, int color);

    void arrow(int layer, int direction, float x, float y, int color);

    void info(int layer, float x, float y, float scale, float opacity);
}
