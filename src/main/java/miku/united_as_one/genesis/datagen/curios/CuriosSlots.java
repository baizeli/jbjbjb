package miku.united_as_one.genesis.datagen.curios;

import dev.xkmc.l2library.compat.curios.CurioEntityBuilder;
import dev.xkmc.l2library.compat.curios.CurioSlotBuilder;
import dev.xkmc.l2library.compat.curios.SlotCondition;
import dev.xkmc.l2library.serial.config.RecordDataProvider;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.data.DataGenerator;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

public final class CuriosSlots extends RecordDataProvider {
    public CuriosSlots(DataGenerator generator) {
        super(generator, Genesis.MOD_ID + " Curios slots");
    }

    @Override
    public void add(BiConsumer<String, Record> map) {
        map.accept(Genesis.MOD_ID + "/curios/entities/genius_genesis_entities", new CurioEntityBuilder(
                new ArrayList<>(List.of(ResourceLocation.withDefaultNamespace("player"))),
                new ArrayList<>(List.of("spellbook", "ring", "necklace", "magic_guide", "crown")),
                SlotCondition.of()
        ));

        slot(map, "crown", 41, 1);
        slot(map, "magic_guide", 201, 2);
        map.accept(Genesis.MOD_ID + "/curios/slots/ring", new CurioSlotBuilder(
                0,
                "",
                2,
                CurioSlotBuilder.Operation.SET
        ));
    }

    private static void slot(BiConsumer<String, Record> map, String name, int order, int count) {
        map.accept(Genesis.MOD_ID + "/curios/slots/" + name, new CurioSlotBuilder(
                order, "curios:slot/" + name + "_slot", count, CurioSlotBuilder.Operation.SET,
                false, true, true, false, SlotCondition.of()));
    }
}
