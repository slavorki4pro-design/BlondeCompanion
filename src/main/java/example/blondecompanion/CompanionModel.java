package example.blondecompanion;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.MathHelper;

public class CompanionModel extends PlayerEntityModel<CompanionEntity> {
    private final ModelPart chest3d;
    private final ModelPart hair3d;
    private final ModelPart leftEye3d;
    private final ModelPart rightEye3d;
    private final ModelPart leftBrow3d;
    private final ModelPart rightBrow3d;

    public CompanionModel(ModelPart root) {
        super(root, true); // true = slim Alex arms
        this.chest3d = this.body.getChild("chest_3d");
        this.hair3d = this.head.getChild("hair_3d");
        this.leftEye3d = this.head.getChild("left_eye_3d");
        this.rightEye3d = this.head.getChild("right_eye_3d");
        this.leftBrow3d = this.head.getChild("left_brow_3d");
        this.rightBrow3d = this.head.getChild("right_brow_3d");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = PlayerEntityModel.getTexturedModelData(Dilation.NONE, true);
        ModelPartData root = modelData.getRoot();

        // 3D Chest volume attached to body
        ModelPartData body = root.getChild("body");
        body.addChild(
            "chest_3d",
            ModelPartBuilder.create().uv(20, 21).cuboid(-3.4F, 1.3F, -3.3F, 6.8F, 3.6F, 2.8F),
            ModelTransform.of(0.0F, 0.0F, 0.0F, 0.32F, 0.0F, 0.0F)
        );

        // 3D Hair & Animated 3D Eyes + Brows attached to head
        ModelPartData head = root.getChild("head");
        ModelPartData hair = head.addChild("hair_3d", ModelPartBuilder.create(), ModelTransform.NONE);

        hair.addChild("back_hair",
            ModelPartBuilder.create().uv(24, 8).cuboid(-4.5F, -8.0F, 3.6F, 9.0F, 11.5F, 1.2F),
            ModelTransform.NONE);
        hair.addChild("left_strand",
            ModelPartBuilder.create().uv(16, 8).cuboid(3.5F, -7.5F, -3.5F, 1.1F, 11.0F, 2.5F),
            ModelTransform.NONE);
        hair.addChild("right_strand",
            ModelPartBuilder.create().uv(0, 8).cuboid(-4.6F, -7.5F, -3.5F, 1.1F, 11.0F, 2.5F),
            ModelTransform.NONE);
        hair.addChild("bangs",
            ModelPartBuilder.create().uv(8, 8).cuboid(-4.0F, -8.2F, -4.65F, 8.0F, 3.6F, 1.0F),
            ModelTransform.NONE);

        // 3D Eyes & Eyebrows for 5 Emotions
        head.addChild("right_eye_3d",
            ModelPartBuilder.create().uv(10, 12).cuboid(-2.8F, -4.2F, -4.25F, 1.6F, 1.4F, 0.4F),
            ModelTransform.NONE);
        head.addChild("left_eye_3d",
            ModelPartBuilder.create().uv(12, 12).cuboid(1.2F, -4.2F, -4.25F, 1.6F, 1.4F, 0.4F),
            ModelTransform.NONE);
        head.addChild("right_brow_3d",
            ModelPartBuilder.create().uv(8, 8).cuboid(-3.0F, -5.0F, -4.35F, 2.0F, 0.6F, 0.4F),
            ModelTransform.NONE);
        head.addChild("left_brow_3d",
            ModelPartBuilder.create().uv(8, 8).cuboid(1.0F, -5.0F, -4.35F, 2.0F, 0.6F, 0.4F),
            ModelTransform.NONE);

        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public void setAngles(CompanionEntity entity, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);

        // Hide chest in beachwear mode if needed or keep smooth breathing motion
        float breathe = MathHelper.sin(animationProgress * 0.1F) * 0.025F;
        this.chest3d.pitch = 0.32F + breathe + Math.abs(MathHelper.sin(limbAngle * 0.6662F)) * 0.08F * limbDistance;
        this.hair3d.pitch = Math.abs(MathHelper.cos(limbAngle * 0.6662F)) * 0.14F * limbDistance;

        // Sitting or Sleeping poses
        if (entity.getMode() == CompanionMode.SLEEP) {
            this.body.pitch = 1.57F;
            this.head.pitch = 0.0F;
        } else if (entity.isSitting() || entity.isCarried()) {
            this.rightLeg.pitch = -1.35F;
            this.leftLeg.pitch = -1.35F;
            this.rightArm.pitch = -0.45F;
            this.leftArm.pitch = -0.45F;
        }

        // AFK beckoning animation: leans slightly forward and waves hand
        if (entity.isAfkBeckon()) {
            this.body.pitch = 0.22F;
            this.rightArm.pitch = -2.2F;
            this.rightArm.roll = MathHelper.sin(animationProgress * 0.35F) * 0.35F;
        }

        // Couple dance arms raised pose
        if (entity.isDancing()) {
            this.rightArm.pitch = -1.35F;
            this.leftArm.pitch = -1.35F;
            this.rightArm.yaw = -0.35F;
            this.leftArm.yaw = 0.35F;
        }

        // 5 Emotions -> 3D Eye & Eyebrow animations
        CompanionEmotion emo = entity.getEmotion();
        this.leftEye3d.pivotX = 0.0F;
        this.rightEye3d.pivotX = 0.0F;
        this.leftEye3d.pivotY = 0.0F;
        this.rightEye3d.pivotY = 0.0F;
        this.leftBrow3d.roll = 0.0F;
        this.rightBrow3d.roll = 0.0F;

        switch (emo) {
            case ANGRY -> {
                this.leftBrow3d.roll = -0.32F;
                this.rightBrow3d.roll = 0.32F;
                this.leftBrow3d.pivotY = 0.4F;
                this.rightBrow3d.pivotY = 0.4F;
            }
            case SHY -> {
                float glance = MathHelper.sin(animationProgress * 0.15F) * 0.35F;
                this.leftEye3d.pivotX = glance;
                this.rightEye3d.pivotX = glance;
                this.leftBrow3d.roll = 0.2F;
                this.rightBrow3d.roll = -0.2F;
            }
            case SURPRISED -> {
                this.leftBrow3d.pivotY = -0.6F;
                this.rightBrow3d.pivotY = -0.6F;
                this.leftEye3d.pivotY = -0.2F;
                this.rightEye3d.pivotY = -0.2F;
            }
            case LOVE -> {
                this.leftEye3d.pivotY = -0.15F;
                this.rightEye3d.pivotY = -0.15F;
                this.leftBrow3d.roll = 0.15F;
                this.rightBrow3d.roll = -0.15F;
            }
            case HAPPY -> {
                // Smooth idle eye look
                float idleLook = MathHelper.sin(animationProgress * 0.05F) * 0.2F;
                this.leftEye3d.pivotX = idleLook;
                this.rightEye3d.pivotX = idleLook;
            }
        }
    }
}
