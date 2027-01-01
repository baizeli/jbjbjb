package miku.united_as_one.genesis.mixin.ironsspellbooks.dagger;

import io.redspace.ironsspellbooks.entity.spells.fiery_dagger.FieryDaggerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = FieryDaggerEntity.class, remap = false)
public interface FieryDaggerAccessor {
    @Accessor("isGrounded")
    void genesis$setGrounded(boolean grounded);

    @Accessor("isGrounded")
    boolean genesis$isGrounded();
}
