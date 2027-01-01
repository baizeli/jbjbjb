package miku.united_as_one.genesis.content.item.curios.rune;

import miku.united_as_one.genesis.content.item.curios.GenesisCurioItem;

public class RunePlusItem extends GenesisCurioItem {
    private final RuneType type;

    public RunePlusItem(RuneType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public RuneType type() {
        return type;
    }
}
