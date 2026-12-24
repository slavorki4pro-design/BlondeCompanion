package example.blondecompanion.mixin;

import example.blondecompanion.BlondeCompanionClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin<T extends LivingEntity> extends BipedEntityModel<T> {
    public PlayerEntityModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void margo$applyCutsceneArmPoses(T entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity)) return;
        int scene = BlondeCompanionClient.activePlayerCutscene;
        if (scene == 1) {
            // Player wraps both arms around Margo in a warm hug!
            this.rightArm.pitch = -1.55F;
            this.leftArm.pitch = -1.55F;
            this.rightArm.yaw = -0.45F;
            this.leftArm.yaw = 0.45F;
            this.rightSleeve.copyTransform(this.rightArm);
            this.leftSleeve.copyTransform(this.leftArm);
        } else if (scene == 2) {
            // Player raises right arm and gently strokes Margo's head!
            float stroke = MathHelper.sin(animationProgress * 0.35F) * 0.14F;
            this.rightArm.pitch = -1.42F + stroke;
            this.rightArm.yaw = -0.22F;
            this.rightArm.roll = -0.10F;
            this.rightSleeve.copyTransform(this.rightArm);
        }
    }
}
