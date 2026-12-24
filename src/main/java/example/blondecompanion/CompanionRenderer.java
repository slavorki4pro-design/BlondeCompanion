package example.blondecompanion;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class CompanionRenderer extends MobEntityRenderer<CompanionEntity, CompanionModel> {
    private static final Identifier TEX_FULL = Identifier.of("blondecompanion", "textures/entity/companion_full.png");
    private static final Identifier TEX_SUMMER = Identifier.of("blondecompanion", "textures/entity/companion_summer.png");
    private static final Identifier TEX_BEACH = Identifier.of("blondecompanion", "textures/entity/companion_beach.png");
    private static final Identifier TEX_NEWYEAR = Identifier.of("blondecompanion", "textures/entity/companion_newyear.png");

    public CompanionRenderer(EntityRendererFactory.Context context) {
        super(context, new CompanionModel(context.getPart(BlondeCompanionClient.COMPANION_LAYER), true), 0.4f);

        BipedEntityModel<CompanionEntity> innerArmor = new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER_SLIM_INNER_ARMOR));
        BipedEntityModel<CompanionEntity> outerArmor = new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER_SLIM_OUTER_ARMOR));
        this.addFeature(new ArmorFeatureRenderer<>(this, innerArmor, outerArmor, context.getModelManager()) {
            @Override
            public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CompanionEntity entity, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
                if (!entity.getEquippedStack(EquipmentSlot.CHEST).isEmpty()) {
                    matrices.push();
                    matrices.scale(1.04F, 1.0F, 1.24F);
                    matrices.translate(0.0F, 0.0F, -0.025F);
                    super.render(matrices, vertexConsumers, light, entity, limbAngle, limbDistance, tickDelta, animationProgress, headYaw, headPitch);
                    matrices.pop();
                } else {
                    super.render(matrices, vertexConsumers, light, entity, limbAngle, limbDistance, tickDelta, animationProgress, headYaw, headPitch);
                }
            }
        });

        this.addFeature(new HeldItemFeatureRenderer<>(this, context.getHeldItemRenderer()));
    }

    @Override
    protected void setupTransforms(CompanionEntity entity, MatrixStack matrices, float animationProgress, float bodyYaw, float tickDelta, float scale) {
        int phoneScene = entity.getAfkPhoneScene();
        if (phoneScene == 3) {
            matrices.translate(0.0, -0.52, 0.0);
        } else if (phoneScene == 4) {
            matrices.translate(0.0, 0.18, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - bodyYaw));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            return;
        }

        if (entity.isSleepingPose()) {
            matrices.translate(0.0, 0.10, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - entity.getSleepYaw()));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            return;
        }

        // Sitting comfortably in player's arms (upright seated pose in front of player's chest!)
        if (entity.isCarriedState() && entity.getVehicle() instanceof PlayerEntity carrier) {
            float carrierYaw = MathHelper.lerpAngleDegrees(tickDelta, carrier.prevBodyYaw, carrier.bodyYaw);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - carrierYaw));
            // Lowered from head riding anchor (-1.15 Y) and shifted forward (+0.52 Z) onto player's arms
            matrices.translate(0.0, -1.15, 0.52);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0F));
            return;
        }

        // Boat or Camel: do NOT apply extra tilting; let vanilla vehicle passenger anchor seat her cleanly
        if (MargoVehicleRideHandler.isRidingBoatOrCamel(entity)) {
            super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
            return;
        }

        // Horse: seated behind player, pressed against back
        if (MargoVehicleRideHandler.isRidingHorseBehindOwner(entity) && entity.getVehicle() instanceof AbstractHorseEntity horse) {
            float horseYaw = MathHelper.lerpAngleDegrees(tickDelta, horse.prevBodyYaw, horse.bodyYaw);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - horseYaw));
            matrices.translate(0.0, -0.05, -0.45);
            return;
        }

        if (entity.isKneelingPet()) {
            matrices.translate(0.0, -0.42, 0.0);
        } else if (entity.getMode() == CompanionMode.SIT) {
            matrices.translate(0.0, -0.52, 0.0);
        }

        super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
    }

    @Override
    public void render(CompanionEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);

        if (entity.isFishingCast()) {
            Vec3d bobber = entity.getBobberPos();
            double dx = bobber.x - MathHelper.lerp(tickDelta, entity.prevX, entity.getX());
            double dy = bobber.y - MathHelper.lerp(tickDelta, entity.prevY, entity.getY());
            double dz = bobber.z - MathHelper.lerp(tickDelta, entity.prevZ, entity.getZ());

            matrices.push();
            VertexConsumer lineConsumer = vertexConsumers.getBuffer(RenderLayer.getLineStrip());
            MatrixStack.Entry entry = matrices.peek();
            for (int i = 0; i <= 16; i++) {
                float p = i / 16.0f;
                float lx = MathHelper.lerp(p, 0.25f, (float) dx);
                float ly = MathHelper.lerp(p, 1.15f, (float) dy) - MathHelper.sin(p * (float) Math.PI) * 0.22f;
                float lz = MathHelper.lerp(p, 0.35f, (float) dz);
                lineConsumer.vertex(entry, lx, ly, lz).color(20, 20, 20, 255).normal(entry, 0.0f, 1.0f, 0.0f);
            }
            matrices.pop();

            matrices.push();
            matrices.translate(dx, dy, dz);
            VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX_FULL));
            Matrix4f mat = matrices.peek().getPositionMatrix();
            float r = 0.08f;
            vc.vertex(mat, -r, -r, 0).color(255, 60, 60, 255).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 1, 0);
            vc.vertex(mat, r, -r, 0).color(255, 60, 60, 255).texture(0.1f, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 1, 0);
            vc.vertex(mat, r, r, 0).color(255, 255, 255, 255).texture(0.1f, 0.1f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 1, 0);
            vc.vertex(mat, -r, r, 0).color(255, 255, 255, 255).texture(0, 0.1f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 1, 0);
            matrices.pop();
        }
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
}
