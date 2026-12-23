package example.blondecompanion;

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
    private static final Identifier BOBBER_TEX = Identifier.of("minecraft", "textures/entity/fishing_hook.png");

    public CompanionRenderer(EntityRendererFactory.Context context) {
        super(context, new CompanionModel(context.getPart(BlondeCompanionClient.COMPANION_LAYER)), 0.4f);
        this.addFeature(new HeldItemFeatureRenderer<>(this, context.getHeldItemRenderer()));
        this.addFeature(new ArmorFeatureRenderer<>(
            this,
            new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER_SLIM_INNER_ARMOR)),
            new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER_SLIM_OUTER_ARMOR)),
            context.getModelManager()
        ));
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
        if (entity.isSleepingPose()) {
            float sleepYaw = entity.getSleepYaw();
            matrices.translate(0.0, 0.14, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-sleepYaw));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            matrices.translate(0.0, -1.42, 0.0);
            return;
        }
        int phoneScene = entity.getAfkPhoneScene();
        if (phoneScene == 3) {
            // Sitting on ground with green iPhone
            super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
            matrices.translate(0.0, -0.58, 0.0);
            return;
        }
        if (phoneScene == 4) {
            // Lying on stomach with green iPhone
            super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
            matrices.translate(0.0, 0.18, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            matrices.translate(0.0, -0.85, 0.0);
            return;
        }
        if (entity.getCutsceneType() == 2 && entity.isKneelingPet()) {
            super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
            matrices.translate(0.0, -0.45, 0.0);
            return;
        }
        if (entity.getMode() == CompanionMode.SIT && !entity.isCarriedState()) {
            super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
            matrices.translate(0.0, -0.58, 0.0);
            return;
        }
        if (entity.isCarriedState() && entity.getVehicle() instanceof PlayerEntity carrier) {
            float carrierYaw = MathHelper.lerpAngleDegrees(tickDelta, carrier.prevBodyYaw, carrier.bodyYaw);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - carrierYaw));
            matrices.translate(0.15, -0.95, 0.52);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(18.0F));
            return;
        }
        super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta, scale);
    }

    @Override
    public void render(CompanionEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
        if (entity.isFishingCast()) {
            renderFishingLineAndBobber(entity, tickDelta, matrices, vertexConsumers, light);
        }
    }

    private void renderFishingLineAndBobber(CompanionEntity entity, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        Vec3d bobber = entity.getBobberPos();
        double ex = MathHelper.lerp(tickDelta, entity.prevX, entity.getX());
        double ey = MathHelper.lerp(tickDelta, entity.prevY, entity.getY());
        double ez = MathHelper.lerp(tickDelta, entity.prevZ, entity.getZ());

        float rad = entity.bodyYaw * MathHelper.RADIANS_PER_DEGREE;
        double handX = -Math.sin(rad) * 0.45 - Math.cos(rad) * 0.35;
        double handY = 1.35;
        double handZ = Math.cos(rad) * 0.45 - Math.sin(rad) * 0.35;

        float dx = (float) (bobber.x - ex);
        float dy = (float) (bobber.y - ey);
        float dz = (float) (bobber.z - ez);

        matrices.push();
        VertexConsumer lineBuf = consumers.getBuffer(RenderLayer.getLineStrip());
        MatrixStack.Entry entry = matrices.peek();
        int steps = 16;
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / (float) steps;
            float px = (float) handX + (dx - (float) handX) * t;
            float py = (float) handY + (dy - (float) handY) * (t * t + t) * 0.5F + 0.15F;
            float pz = (float) handZ + (dz - (float) handZ) * t;
            lineBuf.vertex(entry, px, py, pz).color(20, 20, 20, 255).normal(entry, 0.0F, 1.0F, 0.0F);
        }
        matrices.pop();

        matrices.push();
        matrices.translate(dx, dy, dz);
        matrices.scale(0.45F, 0.45F, 0.45F);
        matrices.multiply(this.dispatcher.getRotation());
        MatrixStack.Entry bEntry = matrices.peek();
        Matrix4f mat = bEntry.getPositionMatrix();
        VertexConsumer bobBuf = consumers.getBuffer(RenderLayer.getEntityCutout(BOBBER_TEX));
        bobBuf.vertex(mat, -0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).texture(0.0F, 1.0F).overlay(0).light(light).normal(bEntry, 0.0F, 1.0F, 0.0F);
        bobBuf.vertex(mat, 0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).texture(1.0F, 1.0F).overlay(0).light(light).normal(bEntry, 0.0F, 1.0F, 0.0F);
        bobBuf.vertex(mat, 0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).texture(1.0F, 0.0F).overlay(0).light(light).normal(bEntry, 0.0F, 1.0F, 0.0F);
        bobBuf.vertex(mat, -0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).texture(0.0F, 0.0F).overlay(0).light(light).normal(bEntry, 0.0F, 1.0F, 0.0F);
        matrices.pop();
    }
}
