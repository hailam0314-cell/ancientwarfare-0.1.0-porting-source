package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;

public class ChestPushcartModel extends EntityModel<ChestPushcartEntity> {
    public static final String LAYER_NAME = "chest_pushcart";
    private final ModelPart body;
    private final ModelPart crates;
    private final ModelPart hitch;
    private final ModelPart frontLeftWheel;
    private final ModelPart frontRightWheel;
    private final ModelPart rearLeftWheel;
    private final ModelPart rearRightWheel;

    public ChestPushcartModel(ModelPart root) {
        this.body = root.getChild("body");
        this.crates = root.getChild("crates");
        this.hitch = root.getChild("hitch");
        this.frontLeftWheel = root.getChild("front_left_wheel");
        this.frontRightWheel = root.getChild("front_right_wheel");
        this.rearLeftWheel = root.getChild("rear_left_wheel");
        this.rearRightWheel = root.getChild("rear_right_wheel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-18, 0, -26, 36, 2, 52)
                .texOffs(0, 0).addBox(-18, 2, -26, 2, 10, 52)
                .texOffs(0, 0).addBox(16, 2, -26, 2, 10, 52)
                .texOffs(0, 0).addBox(-18, 2, -28, 36, 10, 2)
                .texOffs(0, 0).addBox(-18, 2, 26, 36, 10, 2)
                .texOffs(0, 0).addBox(-19, 12, -27, 38, 2, 4)
                .texOffs(0, 0).addBox(-19, 12, 23, 38, 2, 4)
                .texOffs(0, 0).addBox(-19, 12, -27, 4, 2, 54)
                .texOffs(0, 0).addBox(15, 12, -27, 4, 2, 54), PartPose.ZERO);
        root.addOrReplaceChild("crates", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-15, 4, -23, 9, 12, 22)
                .texOffs(0, 0).addBox(-4.5F, 4, -23, 9, 12, 22)
                .texOffs(0, 0).addBox(6, 4, -23, 9, 12, 22)
                .texOffs(0, 0).addBox(-15, 4, 1, 9, 12, 22)
                .texOffs(0, 0).addBox(-4.5F, 4, 1, 9, 12, 22)
                .texOffs(0, 0).addBox(6, 4, 1, 9, 12, 22), PartPose.ZERO);
        root.addOrReplaceChild("hitch", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -0.75F, -18, 1.5F, 1.5F, 20)
                .texOffs(0, 0).addBox(3, -0.75F, -18, 1.5F, 1.5F, 20)
                .texOffs(0, 0).addBox(-5.5F, -0.75F, -20, 11, 1.5F, 2), PartPose.offset(0, 6.75F, -26));
        addWheel(root, "front_left_wheel", -21, -5, -16);
        addWheel(root, "front_right_wheel", 21, -5, -16);
        addWheel(root, "rear_left_wheel", -21, -5, 16);
        addWheel(root, "rear_right_wheel", 21, -5, 16);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void addWheel(PartDefinition root, String name, float x, float y, float z) {
        root.addOrReplaceChild(name, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -5.5F, -5.5F, 5, 11, 11)
                .texOffs(0, 0).addBox(-3.0F, -1.0F, -6.5F, 6, 2, 13)
                .texOffs(0, 0).addBox(-3.0F, -6.5F, -1.0F, 6, 13, 2), PartPose.offset(x, y, z));
    }

    @Override
    public void setupAnim(ChestPushcartEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float wheel = Mth.lerp(ageInTicks - entity.tickCount, entity.wheelRotationPrev, entity.wheelRotation) * Mth.DEG_TO_RAD;
        frontLeftWheel.xRot = wheel;
        frontRightWheel.xRot = wheel;
        rearLeftWheel.xRot = wheel;
        rearRightWheel.xRot = wheel;
        double speed = entity.getDeltaMovement().horizontalDistance();
        hitch.xRot = speed > 0.02D ? 0.0F : 25.0F * Mth.DEG_TO_RAD;
    }

    public void renderBody(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        body.render(poseStack, buffer, packedLight, packedOverlay);
        hitch.render(poseStack, buffer, packedLight, packedOverlay);
    }

    public void renderCrates(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        crates.render(poseStack, buffer, packedLight, packedOverlay);
    }

    public void renderWheels(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        frontLeftWheel.render(poseStack, buffer, packedLight, packedOverlay);
        frontRightWheel.render(poseStack, buffer, packedLight, packedOverlay);
        rearLeftWheel.render(poseStack, buffer, packedLight, packedOverlay);
        rearRightWheel.render(poseStack, buffer, packedLight, packedOverlay);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        renderBody(poseStack, buffer, packedLight, packedOverlay);
        renderCrates(poseStack, buffer, packedLight, packedOverlay);
        renderWheels(poseStack, buffer, packedLight, packedOverlay);
    }
}
