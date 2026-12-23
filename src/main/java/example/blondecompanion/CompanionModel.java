package example.blondecompanion;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.MathHelper;

public class CompanionModel extends PlayerEntityModel<CompanionEntity> {
    private final ModelPart chest3d;
    private final ModelPart hair3d;
    private final ModelPart leftBrow3d;
    private final ModelPart rightBrow3d;
    private final ModelPart leftLid3d;
    private final ModelPart rightLid3d;
    private final ModelPart greenPhone3d;

    public CompanionModel(ModelPart root) {
        super(root, true);
        this.hat.visible = false;
        this.chest3d = this.body.getChild("chest_3d");
        this.hair3d = this.head.getChild("hair_3d");
        this.leftBrow3d = this.head.getChild("left_brow_3d");
        this.rightBrow3d = this.head.getChild("right_brow_3d");
        this.leftLid3d = this.head.getChild("left_lid_3d");
        this.rightLid3d = this.head.getChild("right_lid_3d");
        this.greenPhone3d = this.rightArm.getChild("green_phone_3d");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = PlayerEntityModel.getTexturedModelData(Dilation.NONE, true);
        ModelPartData root = modelData.getRoot();

        // Sculpted slim-waist torso
        ModelPartData body = root.addChild(
            "body",
            ModelPartBuilder.create()
                .uv(16, 16).cuboid(-3.8F, 0.0F, -2.0F, 7.6F, 4.5F, 4.0F)
                .uv(17, 20).cuboid(-3.1F, 4.5F, -1.7F, 6.2F, 4.5F, 3.4F)
                .uv(16, 25).cuboid(-3.9F, 9.0F, -2.0F, 7.8F, 3.0F, 4.0F),
            ModelTransform.NONE
        );

        // Large 3D chest mapped strictly to isolated UV (48, 48)
        body.addChild(
            "chest_3d",
            ModelPartBuilder.create()
                .uv(48, 48).cuboid(-3.9F, 1.0F, -5.2F, 3.75F, 4.6F, 4.3F)
                .uv(52, 48).cuboid(0.15F, 1.0F, -5.2F, 3.75F, 4.6F, 4.3F),
            ModelTransform.of(0.0F, 0.25F, 0.25F, 0.26F, 0.0F, 0.0F)
        );

        // 3D Hair mapped cleanly to UV (24, 0)
        ModelPartData head = root.getChild("head");
        ModelPartData hair = head.addChild("hair_3d", ModelPartBuilder.create(), ModelTransform.NONE);
        hair.addChild("back_hair", ModelPartBuilder.create().uv(24, 0).cuboid(-4.4F, -8.0F, 3.6F, 8.8F, 12.0F, 1.2F), ModelTransform.NONE);
        hair.addChild("left_strand", ModelPartBuilder.create().uv(24, 0).cuboid(3.4F, -7.6F, -3.5F, 1.1F, 11.5F, 2.4F), ModelTransform.NONE);
        hair.addChild("right_strand", ModelPartBuilder.create().uv(24, 0).cuboid(-4.5F, -7.6F, -3.5F, 1.1F, 11.5F, 2.4F), ModelTransform.NONE);
        hair.addChild("bangs", ModelPartBuilder.create().uv(24, 0).cuboid(-4.0F, -8.2F, -4.6F, 8.0F, 3.2F, 0.9F), ModelTransform.NONE);

        // Brows & natural blinking lids
        head.addChild("right_brow_3d", ModelPartBuilder.create().uv(24, 0).cuboid(-3.1F, -5.35F, -4.18F, 2.1F, 0.55F, 0.25F), ModelTransform.NONE);
        head.addChild("left_brow_3d", ModelPartBuilder.create().uv(24, 0).cuboid(1.0F, -5.35F, -4.18F, 2.1F, 0.55F, 0.25F), ModelTransform.NONE);
        head.addChild("right_lid_3d", ModelPartBuilder.create().uv(16, 0).cuboid(-3.0F, -4.95F, -4.08F, 2.0F, 1.95F, 0.12F), ModelTransform.NONE);
        head.addChild("left_lid_3d", ModelPartBuilder.create().uv(16, 0).cuboid(1.0F, -4.95F, -4.08F, 2.0F, 1.95F, 0.12F), ModelTransform.NONE);

        // 3D iPhone in Bright Green Case attached to right_arm (uses green pixel UV at 32, 48)
        ModelPartData rightArm = root.getChild("right_arm");
        ModelPartData phone = rightArm.addChild(
            "green_phone_3d",
            ModelPartBuilder.create()
                // Green case body
                .uv(32, 48).cuboid(-1.5F, 8.2F, -4.2F, 3.2F, 5.4F, 0.65F)
                // Glowing screen face
                .uv(0, 0).cuboid(-1.15F, 8.55F, -3.52F, 2.5F, 4.7F, 0.15F),
            ModelTransform.of(0.0F, 0.0F, 0.0F, -0.35F, 0.18F, 0.0F)
        );
        // Camera bump on back of green case
        phone.addChild(
            "camera_bump",
            ModelPartBuilder.create().uv(24, 0).cuboid(-1.25F, 8.45F, -4.42F, 1.25F, 1.25F, 0.25F),
            ModelTransform.NONE
        );

        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public void setAngles(CompanionEntity entity, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
        this.hat.visible = false;

        this.head.pivotY = 0.0F;
        this.body.pivotY = 0.0F;
        this.rightArm.pivotX = -4.6F;
        this.leftArm.pivotX = 4.6F;
        this.rightArm.pivotY = 2.0F;
        this.leftArm.pivotY = 2.0F;
        this.rightLeg.pivotY = 12.0F;
        this.leftLeg.pivotY = 12.0F;
        this.rightLeg.pivotZ = 0.0F;
        this.leftLeg.pivotZ = 0.0F;
        this.body.pitch = 0.0F;
        this.body.roll = 0.0F;
        this.body.yaw = 0.0F;

        int phoneScene = entity.getAfkPhoneScene();
        this.greenPhone3d.visible = (phoneScene > 0);

        // 1. Sleeping pose
        if (entity.isSleepingPose()) {
            this.head.pitch = 0.0F;
            this.head.yaw = 0.0F;
            this.rightArm.pitch = 0.0F;
            this.leftArm.pitch = 0.0F;
            this.rightLeg.pitch = 0.0F;
            this.leftLeg.pitch = 0.0F;
        }
        // 2. Bridal carry pose
        else if (entity.isCarriedState() || entity.hasVehicle()) {
            this.rightLeg.pitch = -1.35F;
            this.leftLeg.pitch = -1.35F;
            this.rightLeg.yaw = 0.22F;
            this.leftLeg.yaw = -0.22F;
            this.rightArm.pitch = -1.65F;
            this.rightArm.yaw = -0.35F;
            this.leftArm.pitch = -1.65F;
            this.leftArm.yaw = 0.35F;
            this.head.yaw = 0.65F;
            this.head.pitch = -0.18F;
        }
        // 3. Kneeling Pet Cutscene
        else if (entity.getCutsceneType() == 2 && entity.isKneelingPet()) {
            this.rightLeg.pitch = 1.52F;
            this.leftLeg.pitch = 1.52F;
            this.rightLeg.pivotZ = 0.8F;
            this.leftLeg.pivotZ = 0.8F;
            this.body.pitch = -0.08F;
            this.head.pitch = -0.32F;
            this.head.roll = MathHelper.sin(animationProgress * 0.28F) * 0.14F;
            this.rightArm.pitch = -0.45F;
            this.leftArm.pitch = -0.45F;
            this.rightArm.yaw = -0.25F;
            this.leftArm.yaw = 0.25F;
        }
        // 4. AFK Green iPhone Cutscenes (4 random animated poses!)
        else if (phoneScene > 0) {
            float tap = MathHelper.sin(animationProgress * 0.65F) * 0.14F;
            switch (phoneScene) {
                case 1 -> {
                    // Standing & tapping screen with both hands
                    this.head.pitch = 0.34F;
                    this.head.roll = MathHelper.sin(animationProgress * 0.12F) * 0.08F;
                    this.rightArm.pitch = -1.18F;
                    this.rightArm.yaw = -0.38F;
                    this.leftArm.pitch = -1.15F + tap;
                    this.leftArm.yaw = 0.44F;
                    this.greenPhone3d.pitch = -0.35F;
                    this.greenPhone3d.yaw = 0.18F;
                }
                case 2 -> {
                    // Selfie with player: right arm extended high forward, leaning head toward player
                    this.rightArm.pitch = -1.88F;
                    this.rightArm.yaw = -0.22F;
                    this.rightArm.roll = -0.15F;
                    this.greenPhone3d.pitch = 0.25F;
                    this.greenPhone3d.yaw = -0.15F;
                    this.leftArm.pitch = -0.45F;
                    this.leftArm.roll = -0.28F;
                    this.head.roll = -0.24F;
                    this.head.pitch = -0.08F;
                    this.body.roll = -0.10F;
                }
                case 3 -> {
                    // Sitting on ground texting
                    this.rightLeg.pitch = -1.52F;
                    this.leftLeg.pitch = -1.52F;
                    this.rightLeg.yaw = 0.22F;
                    this.leftLeg.yaw = -0.22F;
                    this.rightLeg.pivotZ = -1.2F;
                    this.leftLeg.pivotZ = -1.2F;
                    this.head.pitch = 0.36F;
                    this.rightArm.pitch = -1.12F;
                    this.rightArm.yaw = -0.36F;
                    this.leftArm.pitch = -1.08F + tap;
                    this.leftArm.yaw = 0.42F;
                    this.greenPhone3d.pitch = -0.35F;
                }
                case 4 -> {
                    // Lying on stomach kicking legs playfully while texting
                    this.head.pitch = -1.18F;
                    this.head.roll = MathHelper.sin(animationProgress * 0.14F) * 0.10F;
                    this.rightArm.pitch = -1.95F;
                    this.rightArm.yaw = -0.32F;
                    this.leftArm.pitch = -1.92F + tap;
                    this.leftArm.yaw = 0.36F;
                    this.greenPhone3d.pitch = -0.45F;
                    float kick = MathHelper.sin(animationProgress * 0.28F) * 0.48F;
                    this.rightLeg.pitch = 0.35F + Math.max(0.0F, kick);
                    this.leftLeg.pitch = 0.35F + Math.max(0.0F, -kick);
                }
            }
        }
        // 5. Regular Sitting pose
        else if (entity.getMode() == CompanionMode.SIT) {
            this.rightLeg.pitch = -1.52F;
            this.leftLeg.pitch = -1.52F;
            this.rightLeg.yaw = 0.22F;
            this.leftLeg.yaw = -0.22F;
            this.rightLeg.pivotZ = -1.2F;
            this.leftLeg.pivotZ = -1.2F;
            this.rightArm.pitch = -0.48F;
            this.leftArm.pitch = -0.48F;
            this.rightArm.roll = 0.12F;
            this.leftArm.roll = -0.12F;
        }
        // 6. Standing Hug / Pet Cutscenes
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
        // 7. 8-Move Stationary Couple Dance
        else if (entity.isDancing()) {
            float beat = animationProgress * 0.28F;
            int phase = ((int) (animationProgress / 35.0F)) % 8;

            float bounce = Math.abs(MathHelper.cos(beat)) * 1.3F;
            this.body.pivotY = bounce;
            this.head.pivotY = bounce;
            this.rightArm.pivotY = 2.0F + bounce;
            this.leftArm.pivotY = 2.0F + bounce;

            switch (phase) {
                case 0 -> {
                    this.body.roll = MathHelper.sin(beat) * 0.22F;
                    this.rightArm.pitch = -2.5F + MathHelper.sin(beat) * 0.35F;
                    this.rightArm.roll = 0.45F;
                    this.leftArm.pitch = -2.5F - MathHelper.sin(beat) * 0.35F;
                    this.leftArm.roll = -0.45F;
                    this.head.roll = MathHelper.sin(beat) * 0.18F;
                }
                case 1 -> {
                    this.body.yaw = MathHelper.sin(beat) * 0.42F;
                    this.rightArm.pitch = -1.25F;
                    this.rightArm.yaw = -0.65F;
                    this.leftArm.pitch = -1.25F;
                    this.leftArm.yaw = 0.65F;
                    this.rightLeg.pitch = MathHelper.sin(beat) * 0.45F;
                    this.leftLeg.pitch = -MathHelper.sin(beat) * 0.45F;
                }
                case 2 -> {
                    float clap = Math.abs(MathHelper.sin(beat * 1.5F)) * 0.45F;
                    this.rightArm.pitch = -1.35F;
                    this.rightArm.yaw = -0.65F + clap;
                    this.leftArm.pitch = -1.35F;
                    this.leftArm.yaw = 0.65F - clap;
                    this.head.pitch = MathHelper.sin(beat * 1.5F) * 0.15F;
                }
                case 3 -> {
                    this.body.yaw = -0.28F;
                    this.rightArm.pitch = -1.45F + MathHelper.sin(beat) * 0.2F;
                    this.rightArm.yaw = -0.15F;
                    this.leftArm.pitch = -0.35F;
                    this.leftArm.roll = -0.55F;
                    this.head.yaw = 0.25F;
                }
                case 4 -> {
                    this.rightArm.pitch = -2.2F + MathHelper.sin(beat * 2.0F) * 0.75F;
                    this.leftArm.pitch = -2.2F - MathHelper.sin(beat * 2.0F) * 0.75F;
                    this.rightLeg.pitch = Math.max(0.0F, MathHelper.sin(beat * 2.0F)) * -0.55F;
                    this.leftLeg.pitch = Math.max(0.0F, -MathHelper.sin(beat * 2.0F)) * -0.55F;
                }
                case 5 -> {
                    this.rightArm.pitch = -2.75F;
                    this.rightArm.yaw = -0.45F;
                    this.leftArm.pitch = -2.75F;
                    this.leftArm.yaw = 0.45F;
                    this.body.roll = MathHelper.sin(beat * 0.8F) * 0.25F;
                }
                case 6 -> {
                    this.body.yaw = MathHelper.sin(beat) * 0.65F;
                    this.rightArm.pitch = -1.1F;
                    this.rightArm.roll = 0.75F;
                    this.leftArm.pitch = -1.1F;
                    this.leftArm.roll = -0.75F;
                    this.rightLeg.roll = Math.max(0.0F, MathHelper.sin(beat)) * 0.35F;
                    this.leftLeg.roll = Math.min(0.0F, MathHelper.sin(beat)) * 0.35F;
                }
                default -> {
                    this.body.pitch = 0.28F;
                    this.head.pitch = -0.18F;
                    this.rightArm.pitch = -0.65F;
                    this.rightArm.roll = 0.45F;
                    this.leftArm.pitch = -0.65F;
                    this.leftArm.roll = -0.45F;
                    this.rightLeg.pitch = -0.35F;
                    this.leftLeg.pitch = 0.25F;
                }
            }
        }
        else if (entity.getMode() == CompanionMode.HUG) {
            this.rightArm.pitch = -1.35F;
            this.leftArm.pitch = -1.35F;
            this.rightArm.yaw = -0.25F;
            this.leftArm.yaw = 0.25F;
        }

        this.hair3d.pitch = Math.abs(MathHelper.cos(limbAngle * 0.6662F)) * 0.08F * limbDistance;
        this.chest3d.pitch = 0.26F + Math.abs(MathHelper.sin(limbAngle * 0.6662F)) * 0.06F * limbDistance;

        int blinkCycle = (int) animationProgress % 85;
        boolean blink = entity.isSleepingPose() || entity.getCutsceneType() == 1 || (blinkCycle >= 0 && blinkCycle <= 3);
        this.rightLid3d.visible = blink;
        this.leftLid3d.visible = blink;

        CompanionEmotion emotion = entity.getEmotion();
        this.rightBrow3d.roll = 0.0F;
        this.leftBrow3d.roll = 0.0F;
        this.rightBrow3d.pivotY = 0.0F;
        this.leftBrow3d.pivotY = 0.0F;

        switch (emotion) {
            case HAPPY -> {
                this.rightBrow3d.pivotY = -0.25F;
                this.leftBrow3d.pivotY = -0.25F;
            }
            case ANGRY -> {
                this.rightBrow3d.roll = 0.32F;
                this.leftBrow3d.roll = -0.32F;
                this.rightBrow3d.pivotY = 0.35F;
                this.leftBrow3d.pivotY = 0.35F;
            }
            case SHY -> {
                this.rightBrow3d.roll = -0.20F;
                this.leftBrow3d.roll = 0.20F;
                this.rightBrow3d.pivotY = 0.15F;
                this.leftBrow3d.pivotY = 0.15F;
            }
            case SURPRISED -> {
                this.rightBrow3d.pivotY = -0.65F;
                this.leftBrow3d.pivotY = -0.65F;
            }
            case LOVE -> {
                float pulse = MathHelper.sin(animationProgress * 0.25F) * 0.15F;
                this.rightBrow3d.pivotY = -0.2F + pulse;
                this.leftBrow3d.pivotY = -0.2F + pulse;
            }
        }
    }
}
