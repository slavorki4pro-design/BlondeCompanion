package example.blondecompanion;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.util.math.MathHelper;

public class CompanionModel extends PlayerEntityModel<CompanionEntity> {
    private final ModelPart chestLeft;
    private final ModelPart chestRight;
    private final ModelPart hair3d;
    private final ModelPart santaHat;
    private final ModelPart eyelids;
    private final ModelPart phone3d;
    private final ModelPart penis;

    public CompanionModel(ModelPart root, boolean thinArms) {
        super(root, thinArms);
        this.chestLeft = this.body.getChild("chest_left");
        this.chestRight = this.body.getChild("chest_right");
        this.hair3d = this.head.getChild("hair_3d");
        this.santaHat = this.head.getChild("santa_hat");
        this.eyelids = this.head.getChild("eyelids");
        this.phone3d = this.rightArm.getChild("phone_3d");
        this.penis = this.body.getChild("penis");
        this.hat.visible = false;
        this.jacket.visible = false;
        this.leftSleeve.visible = false;
        this.rightSleeve.visible = false;
        this.leftPants.visible = false;
        this.rightPants.visible = false;
        this.penis.visible = false;
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = PlayerEntityModel.getTexturedModelData(Dilation.NONE, true);
        ModelPartData root = modelData.getRoot();
     root.addChild("ear", ModelPartBuilder.create(), ModelTransform.NONE);
     root.addChild("cloak", ModelPartBuilder.create(), ModelTransform.NONE);

        ModelPartData body = root.addChild(
            "body",
            ModelPartBuilder.create().uv(16, 16).cuboid(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new Dilation(-0.35F, 0.0F, -0.25F)),
            ModelTransform.NONE
        );

        body.addChild(
            "chest_left",
            ModelPartBuilder.create().uv(48, 48).cuboid(0.15F, 1.3F, -4.1F, 3.6F, 3.8F, 3.2F),
            ModelTransform.of(0.0F, 0.0F, 0.0F, 0.30F, -0.05F, 0.0F)
        );
        body.addChild(
            "chest_right",
            ModelPartBuilder.create().uv(48, 48).cuboid(-3.75F, 1.3F, -4.1F, 3.6F, 3.8F, 3.2F),
            ModelTransform.of(0.0F, 0.0F, 0.0F, 0.30F, 0.05F, 0.0F)
        );

        // Simple square-ish penis for sex poses (player participation)
        body.addChild(
            "penis",
            ModelPartBuilder.create().uv(0, 0).cuboid(-1.0F, 8.5F, -5.5F, 2.0F, 4.5F, 2.0F),
            ModelTransform.of(0.0F, 0.0F, 0.0F, -0.6F, 0.0F, 0.0F)
        );

        ModelPartData head = root.getChild("head");

        head.addChild(
            "eyelids",
            ModelPartBuilder.create().uv(8, 8).cuboid(-3.0F, -4.0F, -4.06F, 6.0F, 1.0F, 0.1F),
            ModelTransform.NONE
        );

               ModelPartData hair = head.addChild("hair_3d", ModelPartBuilder.create(), ModelTransform.NONE);
      hair.addChild("back_hair", ModelPartBuilder.create().uv(16, 0).cuboid(-4.2F, -8.0F, 3.6F, 8.4F, 11.5F, 1.0F), ModelTransform.NONE);
hair.addChild("left_strand", ModelPartBuilder.create().uv(16, 0).cuboid(3.4F, -7.5F, -3.5F, 1.0F, 11.0F, 2.2F), ModelTransform.NONE);
hair.addChild("right_strand", ModelPartBuilder.create().uv(16, 0).cuboid(-4.4F, -7.5F, -3.5F, 1.0F, 11.0F, 2.2F), ModelTransform.NONE);




        ModelPartData santa = head.addChild("santa_hat", ModelPartBuilder.create(), ModelTransform.NONE);
        santa.addChild("brim", ModelPartBuilder.create().uv(32, 0).cuboid(-4.5F, -9.2F, -4.5F, 9.0F, 2.0F, 9.0F), ModelTransform.NONE);
        santa.addChild("cap_base", ModelPartBuilder.create().uv(0, 48).cuboid(-3.5F, -11.5F, -3.5F, 7.0F, 2.5F, 7.0F), ModelTransform.of(0.0F, 0.0F, 0.0F, -0.15F, 0.0F, 0.12F));
        santa.addChild("cap_tip", ModelPartBuilder.create().uv(0, 48).cuboid(-2.0F, -13.2F, -1.5F, 4.0F, 2.2F, 4.0F), ModelTransform.of(0.5F, 0.0F, 0.5F, -0.35F, 0.0F, 0.30F));
        santa.addChild("pompom", ModelPartBuilder.create().uv(32, 0).cuboid(1.2F, -13.5F, 1.5F, 2.5F, 2.5F, 2.5F), ModelTransform.NONE);

        ModelPartData rightArm = root.getChild("right_arm");
        rightArm.addChild(
            "phone_3d",
            ModelPartBuilder.create().uv(40, 48).cuboid(-1.5F, 8.5F, -3.2F, 2.2F, 3.8F, 0.5F),
            ModelTransform.of(0.0F, 0.0F, 0.0F, -0.35F, 0.25F, 0.0F)
        );

        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public void setAngles(CompanionEntity entity, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);

        boolean hasChestplate = !entity.getEquippedStack(EquipmentSlot.CHEST).isEmpty();
        this.chestLeft.visible = !hasChestplate;
        this.chestRight.visible = !hasChestplate;

        this.santaHat.visible = (entity.getOutfit() == 3);

        int phoneScene = entity.getAfkPhoneScene();
        this.phone3d.visible = (phoneScene > 0);

        float bounceMul = entity.getSexPose() == CompanionEntity.SEX_TITJOB ? 3.5F : 1.0F;
        float bounce = (MathHelper.sin(limbAngle * 0.85F) * 0.08F * limbDistance
                     + MathHelper.sin(animationProgress * 0.18F) * 0.035F) * bounceMul;
        this.chestLeft.pitch = 0.30F + bounce;
        this.chestRight.pitch = 0.30F + bounce;
        this.chestLeft.roll = MathHelper.cos(limbAngle * 0.66F) * 0.04F * limbDistance * bounceMul;
        this.chestRight.roll = -this.chestLeft.roll;

        boolean isSleeping = entity.getMode() == CompanionMode.SLEEP && entity.isNearBed();
        boolean isPetting = entity.isPettingAnim() || entity.isKneelingPetAnim();
        boolean blink = (animationProgress % 85.0F) < 4.0F;
        this.eyelids.visible = isSleeping || isPetting || blink;

        if (entity.isCarriedState()) {
            this.rightLeg.pitch = -1.45F;
            this.leftLeg.pitch = -1.45F;
            this.rightLeg.yaw = 0.25F;
            this.leftLeg.yaw = -0.25F;
            this.rightArm.pitch = -1.15F;
            this.leftArm.pitch = -1.15F;
            this.rightArm.yaw = -0.35F;
            this.leftArm.yaw = 0.35F;
            this.head.yaw = 0.25F;
        } else if (entity.hasVehicle()) {
            this.rightLeg.pitch = -1.35F;
            this.leftLeg.pitch = -1.35F;
            this.rightLeg.yaw = 0.20F;
            this.leftLeg.yaw = -0.20F;
            if (entity.getVehicle() instanceof AbstractHorseEntity) {
                this.rightArm.pitch = -0.95F;
                this.leftArm.pitch = -0.95F;
                this.rightArm.yaw = -0.30F;
                this.leftArm.yaw = 0.30F;
            }
            } else if (false) {
            this.rightLeg.pitch = 1.45F;
            this.leftLeg.pitch = 1.45F;
            this.head.pitch = 0.18F;
            this.rightArm.pitch = -0.25F;
            this.leftArm.pitch = -0.25F;
        } else if (entity.isSitting() || phoneScene == 3) {
            this.rightLeg.pitch = -1.40F;
            this.leftLeg.pitch = -1.40F;
            this.rightLeg.yaw = 0.22F;
            this.leftLeg.yaw = -0.22F;
            if (phoneScene == 3) {
                this.rightArm.pitch = -0.85F;
                this.leftArm.pitch = -0.85F;
                this.head.pitch = 0.35F;
            } else {
                this.rightArm.pitch = -0.35F;
                this.leftArm.pitch = -0.35F;
            }
        } else if (entity.isHuggingAnim()) {
            this.rightArm.pitch = -1.35F;
            this.leftArm.pitch = -1.35F;
            this.rightArm.yaw = -0.45F;
            this.leftArm.yaw = 0.45F;
            this.head.pitch = 0.12F;
        } else if (entity.isPettingAnim()) {
            this.head.pitch = 0.22F;
            this.head.roll = MathHelper.sin(animationProgress * 0.25F) * 0.08F;
        } else if (entity.isDancingAnim()) {
            float beat = animationProgress * 0.35F;
            this.body.roll = MathHelper.sin(beat) * 0.12F;
            this.rightArm.pitch = -2.2F + MathHelper.sin(beat) * 0.45F;
            this.leftArm.pitch = -2.2F - MathHelper.sin(beat) * 0.45F;
            this.rightLeg.pitch = MathHelper.sin(beat) * 0.35F;
            this.leftLeg.pitch = -MathHelper.sin(beat) * 0.35F;
        } else if (phoneScene == 1 || phoneScene == 2 || phoneScene == 4) {
            if (phoneScene == 2) {
                this.rightArm.pitch = -1.75F;
                this.rightArm.yaw = -0.25F;
                this.leftArm.pitch = -0.95F;
                this.head.roll = -0.18F;
            } else {
                this.rightArm.pitch = -0.95F;
                this.leftArm.pitch = -0.95F;
                this.leftArm.yaw = 0.35F;
                this.head.pitch = 0.30F;
            }
        } else if (entity.isSexPose()) {
            int pose = entity.getSexPose();
            float t = animationProgress * 0.25F;
            this.penis.visible = true;

            if (pose == CompanionEntity.SEX_BLOWJOB) {
                // proper kneeling + sucking head bob
                this.rightLeg.pitch = -0.85F;
                this.leftLeg.pitch = -0.85F;
                this.rightLeg.yaw = 0.12F;
                this.leftLeg.yaw = -0.12F;
                this.body.pitch = 0.28F;
                this.head.pitch = 0.78F + MathHelper.sin(t * 2.1F) * 0.22F;
                this.head.yaw = MathHelper.sin(t * 0.7F) * 0.08F;
                this.rightArm.pitch = -1.35F;
                this.leftArm.pitch = -1.35F;
                this.rightArm.yaw = -0.25F;
                this.leftArm.yaw = 0.25F;
                // penis at mouth
                this.penis.pitch = -1.05F + MathHelper.sin(t * 2.1F) * 0.12F;
                this.penis.pivotY = 5.2F;
                this.penis.pivotZ = -2.2F;
            } else if (pose == CompanionEntity.SEX_DOGGY) {
                this.rightLeg.pitch = -0.9F;
                this.leftLeg.pitch = -0.9F;
                this.rightArm.pitch = -1.4F;
                this.leftArm.pitch = -1.4F;
                this.head.pitch = 0.35F;
                this.body.pitch = 0.15F;
                // penis from behind
                this.penis.pitch = -0.4F;
                this.penis.pivotY = 9.5F;
                this.penis.pivotZ = -6.5F + MathHelper.sin(t * 2.2F) * 0.8F;
            } else if (pose == CompanionEntity.SEX_MISSIONARY) {
                this.rightLeg.pitch = 0.4F + MathHelper.sin(t) * 0.08F;
                this.leftLeg.pitch = 0.4F - MathHelper.sin(t) * 0.08F;
                this.rightLeg.yaw = 0.35F;
                this.leftLeg.yaw = -0.35F;
                this.rightArm.pitch = -0.7F;
                this.leftArm.pitch = -0.7F;
                this.head.pitch = 0.25F;
                this.penis.pitch = -0.3F;
                this.penis.pivotY = 10.0F;
                this.penis.pivotZ = -5.0F + MathHelper.sin(t * 1.8F) * 0.6F;
            } else if (pose == CompanionEntity.SEX_TITJOB) {
                this.rightArm.pitch = -1.55F;
                this.leftArm.pitch = -1.55F;
                this.rightArm.yaw = -0.4F;
                this.leftArm.yaw = 0.4F;
                this.head.pitch = 0.4F;
                // penis between breasts
                this.penis.pitch = -0.7F;
                this.penis.pivotY = 5.5F;
                this.penis.pivotZ = -4.5F;
            }
        } else {
            this.penis.visible = false;
        }
    }
}
