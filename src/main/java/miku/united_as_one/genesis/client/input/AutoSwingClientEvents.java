package miku.united_as_one.genesis.client.input;

import miku.united_as_one.genesis.client.render.trail.MeleeSwingArmHelper;
import miku.united_as_one.genesis.combat.autoswing.IAutoSwingItem;
import miku.united_as_one.genesis.combat.autoswing.SwingPipeline;
import miku.united_as_one.genesis.network.GenesisNetwork;
import miku.united_as_one.genesis.network.packet.AutoSwingInputPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

public final class AutoSwingClientEvents {
    private static boolean wasDown;

    private AutoSwingClientEvents() {
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getConnection() == null) {
            wasDown = false;
            return;
        }
        boolean down = isAutoAttacking(minecraft);
        if (down != wasDown) {
            wasDown = down;
            GenesisNetwork.CHANNEL.sendToServer(AutoSwingInputPacket.of(down));
        }
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        wasDown = false;
    }

    public static void onRenderHand(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getHand() == InteractionHand.MAIN_HAND
                && minecraft.player != null
                && (MeleeSwingArmHelper.hasOwnedProj(minecraft.player) || isAutoAttacking())) {
            event.setCanceled(true);
        }
    }

    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide && isAutoAttacking()) {
            event.setCanceled(true);
        }
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide && isAutoAttacking()) {
            event.setCanceled(true);
        }
    }

    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide && isAutoAttacking()) {
            event.setCanceled(true);
        }
    }

    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getLevel().isClientSide && isAutoAttacking()) {
            event.setCanceled(true);
        }
    }

    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide && isAutoAttacking()) {
            event.setCanceled(true);
        }
    }

    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide && isAutoAttacking()) {
            event.setCanceled(true);
        }
    }

    public static boolean isAutoAttacking() {
        return isAutoAttacking(Minecraft.getInstance());
    }

    private static boolean isAutoAttacking(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.screen != null) {
            return false;
        }
        ItemStack stack = minecraft.player.getMainHandItem();
        if (!(stack.getItem() instanceof IAutoSwingItem autoSwingItem)) {
            return false;
        }
        SwingPipeline pipeline = autoSwingItem.getSwingPipeline(stack);
        return pipeline.swingMode == SwingPipeline.SwingMode.AUTO_HOLD && switch (pipeline.inputMode) {
            case ATTACK_HOLD -> minecraft.options.keyAttack.isDown();
            case USE_HOLD -> minecraft.options.keyUse.isDown();
        };
    }
}
