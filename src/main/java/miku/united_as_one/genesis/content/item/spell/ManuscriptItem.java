package miku.united_as_one.genesis.content.item.spell;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import miku.united_as_one.genesis.client.gui.manuscript.SpellLearningScreen;
import miku.united_as_one.genesis.content.spell.school.SpellSchoolRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class ManuscriptItem extends Item {
    public enum Kind {
        CHAOS, CELESTIAL_SOURCE;

        public SchoolType school() {
            return this == CHAOS ? SpellSchoolRegistry.CHAOS.get() : SpellSchoolRegistry.CELESTIAL_SOURCE.get();
        }
    }

    private final Kind kind;

    public ManuscriptItem(Properties properties, Kind kind) {
        super(kind == Kind.CELESTIAL_SOURCE ? properties.fireResistant() : properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip,
                                @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hover"));
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return kind == Kind.CELESTIAL_SOURCE || super.isFoil(stack);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player,
                                                           @NotNull InteractionHand hand) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SpellLearningScreen.open(this, hand));
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    /** Only the authoritative side confirms learning. Repeated or stale requests are silent. */
    public static void learn(ServerPlayer player, InteractionHand hand, ResourceLocation id) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() || !(stack.getItem() instanceof ManuscriptItem manuscript)) return;
        var spell = SpellRegistry.getSpell(id);
        if (spell == SpellRegistry.none() || !spell.isEnabled() || !manuscript.kind.school().equals(spell.getSchoolType())) return;
        var data = MagicData.getPlayerMagicData(player).getSyncedData();
        if (data.isSpellLearned(spell)) return;
        data.learnSpell(spell);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.playNotifySound(SoundRegistry.LEARN_ELDRITCH_SPELL.get(), SoundSource.MASTER, 1.0F,
                player.getRandom().nextIntBetweenInclusive(9, 11) * .1F);
    }
}
