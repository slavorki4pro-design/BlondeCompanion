package example.blondecompanion.mixin;

import example.blondecompanion.BlondeCompanionClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin<T extends LivingEntity> extends BipedEntityModel<T> {
    @Shadow @Final public ModelPart rightSleeve;
    @Shadow @Final public ModelPart leftSleeve;

    public PlayerEntityModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void margoPlayerCutsceneAngles(T entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        int scene = BlondeCompanionClient.activePlayerCutscene;
        if (scene == 1) {
            this.rightArm.pitch = -1.25F;
            this.leftArm.pitch = -1.25F;
            this.rightArm.yaw = -0.45F;
            this.leftArm.yaw = 0.45F;
            this.rightSleeve.copyTransform(this.rightArm);
            this.leftSleeve.copyTransform(this.leftArm);
        } else if (scene == 2) {
            this.rightArm.pitch = -1.65F;
            this.rightArm.yaw = -0.25F;
            this.rightArm.roll = MathHelper.sin(animationProgress * 0.35F) * 0.15F;
            this.rightSleeve.copyTransform(this.rightArm);
        }
    }
}
