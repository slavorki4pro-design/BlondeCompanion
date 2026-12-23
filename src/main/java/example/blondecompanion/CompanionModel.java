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
        super(root, true); // Slim (Alex) 3px arms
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

        // Bigger 3D Chest volume attached to body (two contoured bust parts for fuller look)
        ModelPartData body = root.getChild("body");
        ModelPartData chest = body.addChild(
            "chest_3d",
            ModelPartBuilder.create()
                .uv(19, 20).cuboid(-3.6F, 1.1F, -4.3F, 3.4F, 4.1F, 3.6F)
                .uv(23, 20).cuboid(0.2F, 1.1F, -4.3F, 3.4F, 4.1F, 3.6F),
            ModelTransform.of(0.0F, 0.2F, 0.2F, 0.28F, 0.0F, 0.0F)
        );

        // 3D Hair rigidly attached to head pivot (0, 0, 0) so it never floats away when sitting
        ModelPartData head = root.getChild("head");
        ModelPartData hair = head.addChild("hair_3d", ModelPartBuilder.create(), ModelTransform.NONE);
        hair.addChild("back_hair", ModelPartBuilder.create().uv(24, 8).cuboid(-4.4F, -8.0F, 3.6F, 8.8F, 11.5F, 1.2F), ModelTransform.NONE);
        hair.addChild("left_strand", ModelPartBuilder.create().uv(16, 8).cuboid(3.4F, -7.5F, -3.5F, 1.1F, 11.0F, 2.4F), ModelTransform.NONE);
        hair.addChild("right_strand", ModelPartBuilder.create().uv(0, 8).cuboid(-4.5F, -7.5F, -3.5F, 1.1F, 11.0F, 2.4F), ModelTransform.NONE);
        hair.addChild("bangs", ModelPartBuilder.create().uv(8, 8).cuboid(-4.0F, -8.2F, -4.6F, 8.0F, 3.6F, 0.9F), ModelTransform.NONE);

        // 3D Eyes & Brows
        head.addChild("right_eye_3d", ModelPartBuilder.create().uv(12, 12).cuboid(-2.8F, -4.2F, -4.25F, 1.6F, 1.4F, 0.4F), ModelTransform.NONE);
        head.addChild("left_eye_3d", ModelPartBuilder.create().uv(12, 12).cuboid(1.2F, -4.2F, -4.25F, 1.6F, 1.4F, 0.4F), ModelTransform.NONE);
        head.addChild("right_brow_3d", ModelPartBuilder.create().uv(8, 8).cuboid(-3.0F, -5.0F, -4.35F, 2.0F, 0.6F, 0.4F), ModelTransform.NONE);
        head.addChild("left_brow_3d", ModelPartBuilder.create().uv(8, 8).cuboid(1.0F, -5.0F, -4.35F, 2.0F, 0.6F, 0.4F), ModelTransform.NONE);

        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public void setAngles(CompanionEntity entity, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);

        // Reset all transforms cleanly
        this.head.pivotY = 0.0F;
        this.body.pivotY = 0.0F;
        this.rightArm.pivotY = 2.0F;
        this.leftArm.pivotY = 2.0F;
        this.rightLeg.pivotY = 12.0F;
        this.leftLeg.pivotY = 12.0F;
        this.body.pitch = 0.0F;
        this.body.roll = 0.0F;
        this.body.yaw = 0.0F;

        // 1. Bridal carry pose (sitting in player's arms, head turned slightly toward player)
        if (entity.hasVehicle()) {
            this.head.pivotY = 6.0F;
            this.body.pivotY = 6.0F;
            this.rightArm.pivotY = 8.0F;
            this.leftArm.pivotY = 8.0F;
            this.rightLeg.pivotY = 18.0F;
            this.leftLeg.pivotY = 18.0F;

            this.rightLeg.pitch = -1.45F;
            this.leftLeg.pitch = -1.45F;
            this.rightLeg.yaw = 0.25F;
            this.leftLeg.yaw = -0.25F;
            this.rightArm.pitch = -0.95F;
            this.rightArm.yaw = -0.45F;
            this.leftArm.pitch = -0.95F;
            this.leftArm.yaw = 0.45F;
            this.head.yaw = 0.52F; // Looking warmly at carrier
            this.head.pitch = -0.15F;
        }
        // 2. Proper sitting on ground (hair stays firmly on head!)
        else if (entity.getMode() == CompanionMode.SIT) {
            this.head.pivotY = 10.0F;
            this.body.pivotY = 10.0F;
            this.rightArm.pivotY = 12.0F;
            this.leftArm.pivotY = 12.0F;
            this.rightLeg.pivotY = 22.0F;
            this.leftLeg.pivotY = 22.0F;

            this.rightLeg.pitch = -1.48F;
            this.leftLeg.pitch = -1.48F;
            this.rightLeg.yaw = 0.22F;
            this.leftLeg.yaw = -0.22F;
            this.rightArm.pitch = -0.45F;
            this.leftArm.pitch = -0.45F;
        }
        // 3. Cutscenes: 1 = Hug embrace, 2 = Petting head lean
        else if (entity.getCutsceneType() == 1) {
            this.body.pitch = 0.14F;
            this.rightArm.pitch = -1.55F;
            this.rightArm.yaw = -0.48F;
            this.leftArm.pitch = -1.55F;
            this.leftArm.yaw = 0.48F;
            this.head.pitch = 0.12F;
            this.head.roll = MathHelper.sin(animationProgress * 0.2F) * 0.08F;
        }
        else if (entity.getCutsceneType() == 2) {
            this.head.pitch = 0.22F;
            this.head.roll = MathHelper.sin(animationProgress * 0.3F) * 0.14F;
            this.rightArm.pitch = -0.35F;
            this.leftArm.pitch = -0.35F;
        }
        // 4. Rich 4-phase couple dance choreography
        else if (entity.isDancing()) {
            float beat = animationProgress * 0.26F;
            int phase = ((int) (animationProgress / 40.0F)) % 4;

            float bounce = Math.abs(MathHelper.cos(beat)) * 1.4F;
            this.body.pivotY = bounce;
            this.head.pivotY = bounce;
            this.rightArm.pivotY = 2.0F + bounce;
            this.leftArm.pivotY = 2.0F + bounce;
            this.body.roll = MathHelper.sin(beat) * 0.22F;

            if (phase == 0) {
                // Phase 0: Both hands raised swaying side to side
                this.rightArm.pitch = -2.4F + MathHelper.sin(beat) * 0.3F;
                this.rightArm.roll = 0.45F;
                this.leftArm.pitch = -2.4F - MathHelper.sin(beat) * 0.3F;
                this.leftArm.roll = -0.45F;
            } else if (phase == 1) {
                // Phase 1: Graceful spin & extended partner arms
                this.body.yaw = MathHelper.sin(beat * 0.5F) * 0.55F;
                this.rightArm.pitch = -1.35F;
                this.rightArm.yaw = -0.35F;
                this.leftArm.pitch = -1.85F;
                this.leftArm.roll = -0.4F;
            } else if (phase == 2) {
                // Phase 2: Rhythmic clapping / chest wave
                this.rightArm.pitch = -1.25F;
                this.rightArm.yaw = -0.55F + Math.abs(MathHelper.sin(beat)) * 0.35F;
                this.leftArm.pitch = -1.25F;
                this.leftArm.yaw = 0.55F - Math.abs(MathHelper.sin(beat)) * 0.35F;
            } else {
                // Phase 3: Energetic hop & alternating arm pumps
                this.rightArm.pitch = -2.1F + MathHelper.sin(beat * 2.0F) * 0.6F;
                this.leftArm.pitch = -2.1F - MathHelper.sin(beat * 2.0F) * 0.6F;
            }
            this.rightLeg.pitch = MathHelper.sin(beat) * 0.5F;
            this.leftLeg.pitch = -MathHelper.sin(beat) * 0.5F;
        }
        // 5. AFK beckoning pose
        else if (entity.isAfkPose()) {
            this.body.pitch = 0.22F;
            this.rightArm.pitch = -2.2F;
            this.rightArm.roll = MathHelper.sin(animationProgress * 0.35F) * 0.35F;
        }
        // 6. Hug mode open arms
        else if (entity.getMode() == CompanionMode.HUG) {
            this.rightArm.pitch = -1.35F;
            this.leftArm.pitch = -1.35F;
            this.rightArm.yaw = -0.25F;
            this.leftArm.yaw = 0.25F;
        }

        // Keep outer hat synced cleanly with head so nothing detaches
        this.hat.copyTransform(this.head);

        // Subtle hair sway without detaching from head
        this.hair3d.pitch = Math.abs(MathHelper.cos(limbAngle * 0.6662F)) * 0.08F * limbDistance;

        // 3D Eyes & Brows emotions
        CompanionEmotion emotion = entity.getEmotion();
        this.rightEye3d.pivotX = 0.0F;
        this.leftEye3d.pivotX = 0.0F;
        this.rightEye3d.pivotY = 0.0F;
        this.leftEye3d.pivotY = 0.0F;
        this.rightBrow3d.roll = 0.0F;
        this.leftBrow3d.roll = 0.0F;
        this.rightBrow3d.pivotY = 0.0F;
        this.leftBrow3d.pivotY = 0.0F;

        switch (emotion) {
            case HAPPY -> {
                this.rightBrow3d.pivotY = -0.3F;
                this.leftBrow3d.pivotY = -0.3F;
            }
            case ANGRY -> {
                this.rightBrow3d.roll = 0.35F;
                this.leftBrow3d.roll = -0.35F;
                this.rightBrow3d.pivotY = 0.4F;
                this.leftBrow3d.pivotY = 0.4F;
            }
            case SHY -> {
                this.rightEye3d.pivotX = 0.35F;
                this.leftEye3d.pivotX = 0.35F;
                this.rightEye3d.pivotY = 0.25F;
                this.leftEye3d.pivotY = 0.25F;
                this.rightBrow3d.roll = -0.22F;
                this.leftBrow3d.roll = 0.22F;
            }
            case SURPRISED -> {
                this.rightBrow3d.pivotY = -0.8F;
                this.leftBrow3d.pivotY = -0.8F;
                this.rightEye3d.pivotY = -0.2F;
                this.leftEye3d.pivotY = -0.2F;
            }
            case LOVE -> {
                float pulse = MathHelper.sin(animationProgress * 0.25F) * 0.2F;
                this.rightEye3d.pivotY = pulse;
                this.leftEye3d.pivotY = pulse;
                this.rightBrow3d.roll = -0.15F;
                this.leftBrow3d.roll = 0.15F;
            }
        }
    }
}
