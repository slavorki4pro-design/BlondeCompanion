package example.blondecompanion;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class CompanionRenderer extends MobEntityRenderer<CompanionEntity, CompanionModel> {
    private static final Identifier TEX_FULL = Identifier.of("blondecompanion", "textures/entity/companion_full.png");
    private static final Identifier TEX_SUMMER = Identifier.of("blondecompanion", "textures/entity/companion_summer.png");
    private static final Identifier TEX_BEACH = Identifier.of("blondecompanion", "textures/entity/companion_beach.png");

    public CompanionRenderer(EntityRendererFactory.Context context) {
        super(context, new CompanionModel(context.getPart(BlondeCompanionClient.COMPANION_LAYER)), 0.4f);
        this.addFeature(new HeldItemFeatureRenderer<>(this, context.getHeldItemRenderer()));
    }

    @Override
    public Identifier getTexture(CompanionEntity entity) {
        return switch (entity.getOutfit()) {
            case 1 -> TEX_SUMMER;
            case 2 -> TEX_BEACH;
            default -> TEX_FULL;
        };
    }

    @Override
    protected void setupTransforms(CompanionEntity entity, MatrixStack matrices, float animationProgress, float bodyYaw, float tickDelta, float scale) {
        // Sleep lying horizontally on bed just like Steve/Player
        if (entity.isSleepingPose()) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - bodyYaw));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90.0F));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(270.0F));
            matrices.translate(0.0, -0.85, 0.0);
            return;
        }
        // Bridal carry: position horizontally in front of player's arms
        if (entity.hasVehicle() && entity.getVehicle() instanceof PlayerEntity) {
            super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
            matrices.translate(0.0, -0.55, 0.48);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(12.0F));
            return;
        }
        super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
    }

    @Override
    public void render(CompanionEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }
}
