package example.blondecompanion;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.MathHelper;

/** Standard Minecraft player geometry and 64x64 skin UV layout. */
public class CompanionModel extends PlayerEntityModel<CompanionEntity> {
    public CompanionModel(ModelPart root, boolean thinArms) {
        super(root, thinArms);
    }

    @Override
    public void setAngles(CompanionEntity entity, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
        if (entity.isSitting()) {
            this.rightLeg.pitch = -1.35F;
            this.leftLeg.pitch = -1.35F;
            this.rightArm.pitch = -0.45F;
            this.leftArm.pitch = -0.45F;
        } else {
            float idle = MathHelper.sin(animationProgress * 0.08F) * 0.025F;
            this.hat.roll = idle;
        }
    }
}
