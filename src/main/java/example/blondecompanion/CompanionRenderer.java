package example.blondecompanion;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.CamelEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class CompanionRenderer extends MobEntityRenderer<CompanionEntity, CompanionModel> {
    private static final Identifier TEX_FULL = Identifier.of(BlondeCompanionMod.MOD_ID, "textures/entity/companion_full.png");
    private static final Identifier TEX_SUMMER = Identifier.of(BlondeCompanionMod.MOD_ID, "textures/entity/companion_summer.png");
    private static final Identifier TEX_BEACH = Identifier.of(BlondeCompanionMod.MOD_ID, "textures/entity/companion_beach.png");
    private static final Identifier TEX_NEWYEAR = Identifier.of(BlondeCompanionMod.MOD_ID, "textures/entity/companion_newyear.png");

    public CompanionRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new CompanionModel(ctx.getPart(BlondeCompanionClient.COMPANION_LAYER), true), 0.45F);
        this.addFeature(new HeldItemFeatureRenderer<>(this, ctx.getHeldItemRenderer()));
        this.addFeature(new ArmorFeatureRenderer<>(
            this,
                        new net.minecraft.client.render.entity.model.BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM_INNER_ARMOR)),
            new net.minecraft.client.render.entity.model.BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM_OUTER_ARMOR)),

            ctx.getModelManager()
        ));
    }

    @Override
    public Identifier getTexture(CompanionEntity entity) {
        return switch (entity.getOutfit()) {
            case 1 -> TEX_SUMMER;
            case 2 -> TEX_BEACH;
            case 3 -> TEX_NEWYEAR;
            default -> TEX_FULL;
        };
    }

       @Override
    protected void setupTransforms(CompanionEntity entity, MatrixStack matrices, float animationProgress, float bodyYaw, float tickDelta, float scale) {
        super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);

          if (entity.isCarriedState()) {
            // Опускаем вниз к груди (-0.85) и выносим вперёд на руки перед игроком (-0.48)
            matrices.translate(0.0, -0.85, -0.48);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0F));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(15.0F));

        } else if (entity.hasVehicle()) {
            if (entity.getVehicle() instanceof AbstractHorseEntity) {
                matrices.translate(0.0, -0.68, 0.48);
            } else if (entity.getVehicle() instanceof CamelEntity) {
                matrices.translate(0.0, -0.75, 0.35);
            } else if (entity.getVehicle() instanceof BoatEntity) {
                matrices.translate(0.0, -0.62, 0.25);
            }
        } else if (entity.isKneelingPetAnim()) {
            matrices.translate(0.0, -0.32, 0.0);
        } else if (entity.isSitting() || entity.getAfkPhoneScene() == 3) {
            matrices.translate(0.0, -0.52, 0.0);
        } else if (entity.getAfkPhoneScene() == 4) {
            matrices.translate(0.0, 0.15, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
        } else if (entity.getMode() == CompanionMode.SLEEP && entity.isNearBed()) {
            matrices.translate(0.0, 0.22, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - entity.getSleepYaw()));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            matrices.translate(0.0, -0.85, 0.0);
        }
    }

    @Override
    public void render(CompanionEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        if (entity.isCarriedState() && entity.getVehicle() != null) {
            float ownerYaw = entity.getVehicle().getBodyYaw();
            entity.bodyYaw = ownerYaw;
            entity.prevBodyYaw = ownerYaw;
            entity.setYaw(ownerYaw);
            entity.headYaw = ownerYaw;
            yaw = ownerYaw;
        }
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }
}
