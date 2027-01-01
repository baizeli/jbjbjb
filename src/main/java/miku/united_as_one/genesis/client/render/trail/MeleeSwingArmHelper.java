package miku.united_as_one.genesis.client.render.trail;

import miku.united_as_one.genesis.combat.meleeproj.MeleeProjBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class MeleeSwingArmHelper {
    private MeleeSwingArmHelper() {}

    public static MeleeProjBase findNewestHeld(Player player) {
        ClientLevel level = Minecraft.getInstance().level;
        if (player == null || level == null || player.level() != level) return null;
        return TrailRender.projectiles(level).newestHeld(player.getUUID());
    }

    public static boolean hasOwnedProj(Player player) {
        ClientLevel level = Minecraft.getInstance().level;
        return player != null && level != null && player.level() == level
                && TrailRender.projectiles(level).hasOwned(player.getUUID());
    }

    public static boolean isUsingMelee(Player player) {
        return findNewestHeld(player) != null;
    }

    public static void aimMainArm(HumanoidModel<?> model, Player player, MeleeProjBase proj, float partialTicks) {
        Vec3 dir = proj.getTipDirWorld(partialTicks);
        double dx = dir.x;
        double dy = dir.y;
        double dz = dir.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float targetYawDeg = (float)(Mth.atan2(-dx, dz) * 57.29577951308232);
        float targetPitchDeg = (float)(-(Mth.atan2(dy, horiz) * 57.29577951308232));
        float bodyYaw = Mth.rotLerp(partialTicks, player.yBodyRotO, player.yBodyRot);
        float relYaw = (float)Math.toRadians(Mth.wrapDegrees(targetYawDeg - bodyYaw));
        float pitch = (float)Math.toRadians(targetPitchDeg);
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        ModelPart arm = left ? model.leftArm : model.rightArm;
        arm.xRot = pitch - 1.5707964f;
        arm.yRot = left ? -relYaw : relYaw;
        arm.zRot = 0.0f;
    }
}
