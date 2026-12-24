package example.blondecompanion;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.MathHelper;

public class CompanionModel extends PlayerEntityModel<CompanionEntity> {
    private final ModelPart chest3d;
    private final ModelPart leftBreast;
    private final ModelPart rightBreast;
    private final ModelPart hair3d;
    private final ModelPart leftBrow;
    private final ModelPart rightBrow;
    private final ModelPart leftEyelid;
    private final ModelPart rightEyelid;
    private final ModelPart greenPhone;

    public CompanionModel(ModelPart root, boolean thinArms) {
        super(root, thinArms);
        this.hat.visible = false;
        this.leftSleeve.visible = false;
        this.rightSleeve.visible = false;
        this.leftPants.visible = false;
        this.rightPants.visible = false;
        this.jacket.visible = false;

        this.chest3d = this.body.getChild("chest_3d");
        this.leftBreast = this.chest3d.getChild("left_breast");
        this.rightBreast = this.chest3d.getChild("right_breast");
        this.hair3d = this.head.getChild("hair_3d");
        this.leftBrow = this.head.getChild("left_brow");
        this.rightBrow = this.head.getChild("right_brow");
        this.leftEyelid = this.head.getChild("left_eyelid");
        this.rightEyelid = this.head.getChild("right_eyelid");
        this.greenPhone = this.rightArm.getChild("green_phone");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = PlayerEntityModel.getTexturedModelData(Dilation.NONE, true);
        ModelPartData root = modelData.getRoot();

        // Slimmer waist torso (width 6.8 instead of 8.0) & slender legs
        root.addChild(
            "body",
            ModelPartBuilder.create().uv(16, 16).cuboid(-3.4F, 0.0F, -1.8F, 6.8F, 12.0F, 3.6F),
            ModelTransform.NONE
        );
        root.addChild(
            "right_leg",
            ModelPartBuilder.create().uv(0, 16).cuboid(-1.8F, 0.0F, -1.8F, 3.6F, 12.0F, 3.6F),
            ModelTransform.pivot(-1.8F, 12.0F, 0.0F)
        );
        root.addChild(
            "left_leg",
            ModelPartBuilder.create().uv(16, 48).cuboid(-1.8F, 0.0F, -1.8F, 3.6F, 12.0F, 3.6F),
            ModelTransform.pivot(1.8F, 12.0F, 0.0F)
        );
        root.addChild(
            "right_arm",
            ModelPartBuilder.create().uv(40, 16).cuboid(-2.0F, -2.0F, -1.7F, 3.0F, 12.0F, 3.4F),
            ModelTransform.pivot(-4.4F, 2.0F, 0.0F)
        );
        root.addChild(
            "left_arm",
            ModelPartBuilder.create().uv(32, 48).cuboid(-1.0F, -2.0F, -1.7F, 3.0F, 12.0F, 3.4F),
            ModelTransform.pivot(4.4F, 2.0F, 0.0F)
        );

        ModelPartData body = root.getChild("body");
        // Feminine 3D Bust with separate left/right physics pivots
        ModelPartData chest = body.addChild(
            "chest_3d",
            ModelPartBuilder.create(),
            ModelTransform.of(0.0F, 2.3F, -1.6F, 0.34F, 0.0F, 0.0F)
        );
        chest.addChild(
            "right_breast",
            ModelPartBuilder.create().uv(48, 48).cuboid(-3.3F, -1.2F, -2.4F, 3.2F, 3.8F, 3.2F),
            ModelTransform.NONE
        );
        chest.addChild(
            "left_breast",
            ModelPartBuilder.create().uv(52, 48).cuboid(0.1F, -1.2F, -2.4F, 3.2F, 3.8F, 3.2F),
            ModelTransform.NONE
        );

        ModelPartData head = root.getChild("head");
        ModelPartData hair = head.addChild("hair_3d", ModelPartBuilder.create(), ModelTransform.NONE);
        hair.addChild("back_hair", ModelPartBuilder.create().uv(24, 0).cuboid(-4.4F, -8.0F, 3.5F, 8.8F, 11.5F, 1.2F), ModelTransform.NONE);
        hair.addChild("left_strand", ModelPartBuilder.create().uv(24, 0).cuboid(3.6F, -7.8F, -3.6F, 1.0F, 11.0F, 2.6F), ModelTransform.NONE);
        hair.addChild("right_strand", ModelPartBuilder.create().uv(24, 0).cuboid(-4.6F, -7.8F, -3.6F, 1.0F, 11.0F, 2.6F), ModelTransform.NONE);
        hair.addChild("bangs", ModelPartBuilder.create().uv(24, 0).cuboid(-4.0F, -8.2F, -4.6F, 8.0F, 3.2F, 0.9F), ModelTransform.NONE);

        head.addChild("left_brow", ModelPartBuilder.create().uv(24, 0).cuboid(0.8F, -5.4F, -4.25F, 2.4F, 0.5F, 0.3F), ModelTransform.NONE);
        head.addChild("right_brow", ModelPartBuilder.create().uv(24, 0).cuboid(-3.2F, -5.4F, -4.25F, 2.4F, 0.5F, 0.3F), ModelTransform.NONE);

        // 1-pixel high eyelids at y=-4.0 (matches 1-pixel eyes on skin y=12)
        head.addChild("left_eyelid", ModelPartBuilder.create().uv(10, 8).cuboid(1.0F, -4.0F, -4.12F, 2.0F, 1.0F, 0.2F), ModelTransform.NONE);
        head.addChild("right_eyelid", ModelPartBuilder.create().uv(10, 8).cuboid(-3.0F, -4.0F, -4.12F, 2.0F, 1.0F, 0.2F), ModelTransform.NONE);

        // 3D iPhone in green case
        ModelPartData rArm = root.getChild("right_arm");
        ModelPartData phone = rArm.addChild(
            "green_phone",
            ModelPartBuilder.create().uv(34, 34).cuboid(-1.5F, 8.5F, -4.2F, 3.0F, 5.2F, 0.7F),
            ModelTransform.of(0.0F, 0.0F, 0.0F, -0.35F, 0.0F, 0.0F)
        );
        phone.addChild("phone_screen", ModelPartBuilder.create().uv(44, 34).cuboid(-1.2F, 8.9F, -4.35F, 2.4F, 4.4F, 0.2F), ModelTransform.NONE);

        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public void setAngles(CompanionEntity entity, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);

        this.hat.visible = false;
        this.leftSleeve.visible = false;
        this.rightSleeve.visible = false;
        this.leftPants.visible = false;
        this.rightPants.visible = false;
        this.jacket.visible = false;
        this.chest3d.visible = true;

        float t = animationProgress;

        // Eye blinking
        int blinkCycle = (int) (t % 85);
        boolean blinking = (blinkCycle >= 80 && blinkCycle <= 83) || entity.isSleepingPose();
        this.leftEyelid.visible = blinking;
        this.rightEyelid.visible = blinking;

        // 3D Breast Jiggle Physics
        float breath = MathHelper.sin(t * 0.11F) * 0.03F;
        float stepBounce = Math.abs(MathHelper.sin(limbAngle * 0.6662F)) * 0.14F * limbDistance;
        float airVelocity = MathHelper.clamp((float) entity.getVelocity().y * -0.45F, -0.25F, 0.25F);
        float sway = MathHelper.cos(limbAngle * 0.6662F) * 0.08F * limbDistance;

        this.chest3d.pitch = 0.34F + breath + stepBounce + airVelocity;
        this.rightBreast.roll = sway;
        this.leftBreast.roll = sway;

        int phoneScene = entity.getAfkPhoneScene();
        this.greenPhone.visible = (phoneScene > 0);

        this.body.pitch = 0.0F;
        this.body.roll = 0.0F;
        this.leftLeg.roll = 0.0F;
        this.rightLeg.roll = 0.0F;
        this.leftArm.roll = 0.0F;
        this.rightArm.roll = 0.0F;

        if (phoneScene > 0) {
            if (phoneScene == 1) {
                this.rightArm.pitch = -1.15F + MathHelper.sin(t * 0.45F) * 0.08F;
                this.rightArm.yaw = -0.35F;
                this.leftArm.pitch = -1.10F + MathHelper.cos(t * 0.55F) * 0.12F;
                this.leftArm.yaw = 0.35F;
                this.head.pitch = 0.28F;
            } else if (phoneScene == 2) {
                this.rightArm.pitch = -1.75F;
                this.rightArm.yaw = -0.25F;
                this.leftArm.pitch = -0.45F;
                this.leftArm.roll = -0.35F;
                this.head.roll = -0.22F;
            } else if (phoneScene == 3) {
                this.rightLeg.pitch = -1.45F;
                this.leftLeg.pitch = -1.45F;
                this.rightArm.pitch = -1.05F;
                this.leftArm.pitch = -1.00F + MathHelper.sin(t * 0.4F) * 0.1F;
                this.head.pitch = 0.32F;
            } else {
                this.head.pitch = -0.45F;
                this.rightArm.pitch = -1.35F;
                this.leftArm.pitch = -1.35F;
                this.rightLeg.pitch = 0.25F + MathHelper.sin(t * 0.25F) * 0.28F;
                this.leftLeg.pitch = 0.25F - MathHelper.sin(t * 0.25F) * 0.28F;
            }
        } else if (MargoVehicleRideHandler.isRidingHorseBehindOwner(entity)) {
            // Riding behind player on horse: leaning against player's back, arms wrapped around waist
            this.body.pitch = 0.18F;
            this.rightLeg.pitch = -1.30F;
            this.leftLeg.pitch = -1.30F;
            this.rightLeg.roll = 0.38F;
            this.leftLeg.roll = -0.38F;
            this.rightArm.pitch = -1.20F;
            this.leftArm.pitch = -1.20F;
            this.rightArm.yaw = -0.45F;
            this.leftArm.yaw = 0.45F;
            this.head.yaw = 0.28F;
        } else if (MargoVehicleRideHandler.isRidingBoatOrCamel(entity)) {
            // Clean seated pose inside boat or on camel
            this.rightLeg.pitch = -1.45F;
            this.leftLeg.pitch = -1.45F;
            this.rightLeg.yaw = 0.15F;
            this.leftLeg.yaw = -0.15F;
            this.rightArm.pitch = -0.40F;
            this.leftArm.pitch = -0.40F;
        } else if (entity.isSleepingPose()) {
            this.head.pitch = 0.0F;
            this.head.yaw = 0.0F;
            this.rightArm.pitch = -0.10F;
            this.leftArm.pitch = -0.10F;
            this.rightLeg.pitch = 0.0F;
            this.leftLeg.pitch = 0.0F;
        } else if (entity.isCarriedState()) {
            // Sitting comfortably in player's arms, arms around player's neck, looking at player
            this.rightLeg.pitch = -1.48F;
            this.leftLeg.pitch = -1.48F;
            this.rightLeg.roll = 0.06F;
            this.leftLeg.roll = -0.06F;
            this.rightArm.pitch = -1.85F;
            this.leftArm.pitch = -1.85F;
            this.rightArm.yaw = 0.42F;
            this.leftArm.yaw = -0.42F;
            this.head.yaw = 0.55F;
            this.head.pitch = -0.12F;
        } else if (entity.isKneelingPet()) {
            // Clean kneeling pose on knees when petted while sitting!
            this.body.pitch = 0.08F;
            this.rightLeg.pitch = 1.48F;
            this.leftLeg.pitch = 1.48F;
            this.rightLeg.roll = 0.12F;
            this.leftLeg.roll = -0.12F;
            this.head.pitch = -0.32F;
            this.head.roll = MathHelper.sin(t * 0.25F) * 0.12F;
            this.rightArm.pitch = -0.35F;
            this.leftArm.pitch = -0.35F;
        } else if (entity.getMode() == CompanionMode.SIT) {
            this.rightLeg.pitch = -1.45F;
            this.leftLeg.pitch = -1.45F;
            this.rightLeg.yaw = 0.16F;
            this.leftLeg.yaw = -0.16F;
            this.rightArm.pitch = -0.35F;
            this.leftArm.pitch = -0.35F;
        } else if (entity.getCutsceneType() == 1) {
            // Mutual hug pose: arms wrapped forward around player
            this.body.pitch = 0.10F;
            this.rightArm.pitch = -1.55F;
            this.leftArm.pitch = -1.55F;
            this.rightArm.yaw = -0.42F;
            this.leftArm.yaw = 0.42F;
            this.head.roll = 0.18F;
        } else if (entity.getCutsceneType() == 2) {
            this.head.pitch = -0.25F;
            this.head.roll = MathHelper.sin(t * 0.25F) * 0.14F;
        } else if (entity.isDancing()) {
            int phase = ((int) (t / 40)) % 8;
            float beat = MathHelper.sin(t * 0.32F);
            float fast = MathHelper.cos(t * 0.64F);
            switch (phase) {
                case 0 -> { this.rightArm.pitch = -2.35F + beat * 0.35F; this.leftArm.pitch = -2.35F - beat * 0.35F; this.body.roll = beat * 0.14F; }
                case 1 -> { this.body.roll = beat * 0.22F; this.rightArm.roll = 0.75F + beat * 0.25F; this.leftArm.roll = -0.75F - beat * 0.25F; }
                case 2 -> { this.rightArm.pitch = -1.25F; this.leftArm.pitch = -1.25F; this.rightArm.yaw = -0.35F + Math.abs(fast) * 0.35F; this.leftArm.yaw = 0.35F - Math.abs(fast) * 0.35F; }
                case 3 -> { this.rightArm.pitch = -1.85F + beat * 0.4F; this.leftArm.pitch = -0.45F; this.head.yaw = beat * 0.35F; }
                case 4 -> { this.rightArm.pitch = -2.55F; this.leftArm.pitch = -0.25F; this.body.pitch = 0.15F; }
                case 5 -> { this.rightArm.pitch = -2.75F; this.leftArm.pitch = -2.75F; this.rightArm.roll = -0.32F; this.leftArm.roll = 0.32F; }
                case 6 -> { this.body.yaw = beat * 0.45F; this.rightArm.roll = 0.95F; this.leftArm.roll = -0.95F; }
                default -> { this.body.pitch = 0.32F; this.rightArm.pitch = -0.65F; this.leftArm.pitch = -0.65F; }
            }
        } else {
            this.hair3d.pitch = Math.abs(MathHelper.cos(limbAngle * 0.6662F)) * 0.12F * limbDistance;
        }

        CompanionEmotion em = entity.getEmotion();
        this.leftBrow.roll = 0.0F;
        this.rightBrow.roll = 0.0F;
        this.leftBrow.pivotY = 0.0F;
        this.rightBrow.pivotY = 0.0F;
        switch (em) {
            case ANGRY -> { this.leftBrow.roll = -0.35F; this.rightBrow.roll = 0.35F; this.leftBrow.pivotY = 0.6F; this.rightBrow.pivotY = 0.6F; }
            case SHY -> { this.leftBrow.roll = 0.22F; this.rightBrow.roll = -0.22F; }
            case SURPRISED -> { this.leftBrow.pivotY = -0.9F; this.rightBrow.pivotY = -0.9F; }
            case LOVE -> { this.leftBrow.roll = 0.18F; this.rightBrow.roll = -0.18F; this.leftBrow.pivotY = -0.3F; this.rightBrow.pivotY = -0.3F; }
            default -> {}
        }
    }
}
