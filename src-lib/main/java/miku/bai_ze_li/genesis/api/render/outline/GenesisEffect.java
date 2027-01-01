package miku.bai_ze_li.genesis.api.render.outline;

public enum GenesisEffect {
    BLACK_RED("black_red"),
    BLUE_WHITE("blue_white"),
    RAINBOW("rainbow");

    private static final GenesisEffect[] ORDINAL_CACHE = values();

    private final String id;

    GenesisEffect(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
    public static GenesisEffect fromOrdinal(int ordinal) {
        return (ordinal >= 0 && ordinal < ORDINAL_CACHE.length) ? ORDINAL_CACHE[ordinal] : null;
    }

    public static GenesisEffect byId(String id) {
        if (id == null) {
            return null;
        }
        for (GenesisEffect effect : ORDINAL_CACHE) {
            if (effect.isId(id)) {
                return effect;
            }
        }
        return null;
    }

    public static int getEffectCount() {
        return ORDINAL_CACHE.length;
    }

    public static GenesisEffect[] getCachedValues() {
        return ORDINAL_CACHE.clone();
    }

    public boolean isId(String testId) {
        return this.id == testId || this.id.equals(testId);
    }
}
