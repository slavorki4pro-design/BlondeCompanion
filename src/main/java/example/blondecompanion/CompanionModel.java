package example.blondecompanion;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class CompanionModel extends GeoModel<CompanionEntity> {
    @Override
    public Identifier getModelResource(CompanionEntity animatable) {
        return Identifier.of("blondecompanion", "geo/companion.geo.json");
    }

    @Override
    public Identifier getTextureResource(CompanionEntity animatable) {
        return Identifier.of("blondecompanion", "textures/entity/companion.png");
    }

    @Override
    public Identifier getAnimationResource(CompanionEntity animatable) {
        return Identifier.of("blondecompanion", "animations/companion.animation.json");
    }

    @Override
    public void setCustomAnimations(CompanionEntity entity, long instanceId, AnimationState<CompanionEntity> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);

        GeoBone head = getAnimationProcessor().getBone("head");
        GeoBone rightArm = getAnimationProcessor().getBone("right_arm");
        GeoBone leftArm = getAnimationProcessor().getBone("left_arm");
        GeoBone rightLeg = getAnimationProcessor().getBone("right_leg");
        GeoBone leftLeg = getAnimationProcessor().getBone("left_leg");
        GeoBone hair3d = getAnimationProcessor().getBone("hair_3d");
        GeoBone chest3d = getAnimationProcessor().getBone("chest_3d");

        EntityModelData entityData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
        if (head != null && entityData != null) {
            head.setRotX(entityData.headPitch() * MathHelper.RADIANS_PER_DEGREE);
            head.setRotY(entityData.netHeadYaw() * MathHelper.RADIANS_PER_DEGREE);
        }

        float limbSwing = animationState.getLimbSwing();
        float limbSwingAmount = animationState.getLimbSwingAmount();
        float ageInTicks = entity.age + animationState.getPartialTick();

        if (entity.isSitting()) {
            if (rightLeg != null) rightLeg.setRotX(1.35F);
            if (leftLeg != null) leftLeg.setRotX(1.35F);
            if (rightArm != null) rightArm.setRotX(0.45F);
            if (leftArm != null) leftArm.setRotX(0.45F);
        } else {
            float swing = MathHelper.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
            if (rightLeg != null) rightLeg.setRotX(swing);
            if (leftLeg != null) leftLeg.setRotX(-swing);
            if (rightArm != null) rightArm.setRotX(-swing * 0.7F);
            if (leftArm != null) leftArm.setRotX(swing * 0.7F);
        }

        // Лёгкое покачивание 3D-волос и груди при дыхании и беге
        if (hair3d != null) {
            hair3d.setRotX(-Math.abs(MathHelper.cos(limbSwing * 0.6662F)) * 0.15F * limbSwingAmount);
        }
        if (chest3d != null) {
            float bounce = MathHelper.sin(ageInTicks * 0.1F) * 0.02F + Math.abs(MathHelper.sin(limbSwing * 0.6662F)) * 0.08F * limbSwingAmount;
            chest3d.setRotX(bounce);
        }
    }
}
