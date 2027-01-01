package miku.united_as_one.genesis.client.render.wing;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

final class WingModel {
    private static final float DEGREE = (float) (Math.PI / 180);
    private final ModelPart root;
    private final ModelPart left;
    private final ModelPart right;

    WingModel(ModelPart root) {
        this.root = root;
        left = root.getChild("left_spell_wing");
        right = root.getChild("right_spell_wing");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition rootDefinition = mesh.getRoot();

        rootDefinition.addOrReplaceChild("left_spell_wing",
                CubeListBuilder.create()
                        .texOffs(0, -77)
                        .addBox(0.0F, -20.0F, 0.0F, 0.0F, 43.0F, 77.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, -1.309F, 0.0F));
        rootDefinition.addOrReplaceChild("right_spell_wing",
                CubeListBuilder.create()
                        .texOffs(0, -29)
                        .addBox(0.0F, -20.0F, 0.0F, 0.0F, 43.0F, 77.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 1.309F, 0.0F));

        return LayerDefinition.create(mesh, 154, 128);
    }

    ModelPart pose(WingAnimation motion) {
        float idle = motion.idleWeight();
        root.y = 10 * idle;
        left.setPos(-10 * idle, 1 - 20 * idle, 5 * idle);
        right.setPos(10 * idle, 1 - 20 * idle, 5 * idle);
        float pitch = motion.pitch * DEGREE;
        float yaw = motion.yaw * DEGREE - 1.309F;
        float roll = motion.roll * DEGREE;
        left.setRotation(pitch, yaw, roll);
        right.setRotation(pitch, -yaw, -roll);
        return root;
    }
}
