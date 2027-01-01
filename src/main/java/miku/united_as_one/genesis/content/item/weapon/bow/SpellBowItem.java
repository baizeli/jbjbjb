package miku.united_as_one.genesis.content.item.weapon.bow;

import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import io.redspace.ironsspellbooks.setup.PacketDistributor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

public abstract class SpellBowItem extends BowItem {
    private final int tooltipLines;
    private final String spellId;
    private final Supplier<SchoolType> school;
    private final int manaCost;
    private final int durabilityCost;

    protected SpellBowItem(Properties properties, int tooltipLines, String spellId, Supplier<SchoolType> school,
                           int manaCost, int durabilityCost) {
        super(properties);
        this.tooltipLines = tooltipLines;
        this.spellId = spellId;
        this.school = school;
        this.manaCost = manaCost;
        this.durabilityCost = durabilityCost;
    }

    @Override
    public final void releaseUsing(@NotNull ItemStack stack, @NotNull Level level,
                                   @NotNull LivingEntity user, int timeLeft) {
        if (!(level instanceof ServerLevel server) || !(user instanceof ServerPlayer player)) return;
        float power = getPowerForTime(getUseDuration(stack) - timeLeft);
        if (power < 0.5F) return;

        shoot(stack, server, player, power);
        if (player.getAbilities().instabuild) return;
        stack.hurtAndBreak(durabilityCost, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
        var cast = new SpellOnCastEvent(player, spellId, 1, manaCost, school.get(), CastSource.SWORD);
        MinecraftForge.EVENT_BUS.post(cast);
        var magic = MagicData.getPlayerMagicData(player);
        float previous = magic.getMana();
        // A partial mana pool has always allowed a shot. Keep the lower bound at zero.
        magic.setMana(Math.max(previous - cast.getManaCost(), 0));
        if (previous != magic.getMana()) PacketDistributor.sendToPlayer(player, new SyncManaPacket(magic));
    }

    protected abstract void shoot(ItemStack stack, ServerLevel level, ServerPlayer player, float power);

    @Override
    public @NotNull Predicate<ItemStack> getAllSupportedProjectiles() {
        return stack -> stack.getItem() instanceof ArrowItem;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == Enchantments.POWER_ARROWS;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        for (int i = 1; i <= this.tooltipLines; i++) {
            tooltip.add(Component.translatable(getDescriptionId() + ".tooltip." + i)
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
