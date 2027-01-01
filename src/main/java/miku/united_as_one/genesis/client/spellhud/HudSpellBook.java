package miku.united_as_one.genesis.client.spellhud;

import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager.SelectionOption;
import io.redspace.ironsspellbooks.capabilities.magic.PlayerCooldowns;
import io.redspace.ironsspellbooks.compat.Curios;
import miku.united_as_one.genesis.client.spellhud.animation.SpellBook;
import miku.united_as_one.genesis.client.spellhud.animation.SpellCardEngine;

import java.util.ArrayList;
import java.util.List;

/** A list supplied by Iron's can change in place. Never key the cache on list identity. */
final class HudSpellBook {
    private static final float[] EMPTY = {};
    private List<SpellBook.CardDefinition> definitions = List.of();
    private int generation;
    private int schoolTick;
    private float[] cooldowns = EMPTY;

    void update(List<SelectionOption> spells, PlayerCooldowns timers, int tick, SpellCardEngine engine) {
        boolean changed = spells.size() != definitions.size();
        boolean checkSchools = schoolTick != tick;
        if (changed) cooldowns = new float[spells.size()];
        for (int i = 0; i < spells.size(); i++) {
            SelectionOption option = spells.get(i);
            var spell = option.spellData.getSpell();
            float value = timers.getCooldownPercent(spell);
            cooldowns[i] = Float.isFinite(value) ? value : 0;
            if (!changed) {
                SpellBook.CardDefinition cached = definitions.get(i);
                changed = !cached.spellId().equals(spell.getSpellId())
                        || cached.frameKind() != frameKind(option)
                        || (checkSchools && cached.color() != color(option));
            }
        }
        schoolTick = tick;
        if (!changed) return;

        List<SpellBook.CardDefinition> cards = new ArrayList<>(spells.size());
        for (int i = 0; i < spells.size(); i++) {
            SelectionOption option = spells.get(i);
            cards.add(new SpellBook.CardDefinition(option.spellData.getSpell().getSpellId(),
                    color(option), frameKind(option)));
        }
        generation = generation == Integer.MAX_VALUE ? 1 : generation + 1;
        SpellBook book = new SpellBook(generation, cards);
        definitions = book.cards();
        engine.configureSpellBook(book);
    }

    private static int frameKind(SelectionOption option) {
        return Curios.SPELLBOOK_SLOT.equals(option.slot) ? 1 : 0;
    }

    private static int color(SelectionOption option) {
        var school = option.spellData.getSpell().getSchoolType();
        return SpellSchoolColors.colorFor(school == null ? null : school.getId().getPath());
    }

    void clear() {
        definitions = List.of();
        generation = 0;
        cooldowns = EMPTY;
    }

    int generation() {
        return generation;
    }

    float[] cooldowns() {
        return cooldowns;
    }
}
