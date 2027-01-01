package miku.united_as_one.genesis.content.damage;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public final class DamageTypes {
    public static final ResourceKey<DamageType> CHAOS_MAGIC = create("chaos_magic");
    public static final ResourceKey<DamageType> CELESTIAL_SOURCE_MAGIC = create("celestial_source_magic");
    public static final ResourceKey<DamageType> BLOOD_FIELD = create("blood_field");

    private DamageTypes() {
    }

    private static ResourceKey<DamageType> create(String id) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Genesis.id(id));
    }
}
