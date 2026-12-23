package example.blondecompanion;

import net.minecraft.client.model.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/**
 * Blonde Companion model for Minecraft 1.21.1 / Fabric.
 * Uses the existing companion.png texture atlas.
 */
public class CompanionModel extends EntityModel<CompanionEntity> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart hairBack;
    private final ModelPart hairFront;

    public CompanionModel() {
        this(getTexturedModelData().createModel());
    }

    private CompanionModel(ModelPart root) {
        super(net.minecraft.client.render.RenderLayer::getEntityCutoutNoCull);
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.hairBack = head.getChild("hair_back");
        this.hairFront = head.getChild("hair_front");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        // Head: slightly oversized, smooth-looking block shape.
        ModelPartData head = root.addChild("head",
            ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4, -8, -4, 8, 8, 8)
                .uv(32, 0).cuboid(-4.5F, -8.5F, -4.5F, 9, 3, 9),
            ModelTransform.pivot(0, 0, 0));

        // Long hair behind the head, plus two side locks and a front fringe.
        head.addChild("hair_back",
            ModelPartBuilder.create()
                .uv(0, 32).cuboid(-4, -5, 3.2F, 8, 10, 2.2F)
                .uv(24, 32).cuboid(-4.6F, -5, -2.0F, 1.6F, 9, 4)
                .uv(36, 32).cuboid(3.0F, -5, -2.0F, 1.6F, 9, 4),
            ModelTransform.NONE);

        head.addChild("hair_front",
            ModelPartBuilder.create()
                .uv(32, 0).cuboid(-4.2F, -6.5F, -4.65F, 8.4F, 2.2F, 1.0F),
            ModelTransform.NONE);

        // White modern top, with a slightly raised outer layer.
        root.addChild("body",
            ModelPartBuilder.create()
                .uv(16, 16).cuboid(-4, 0, -2, 8, 12, 4)
                .uv(40, 16).cuboid(-4.35F, 1, -2.3F, 8.7F, 7, 4.6F),
            ModelTransform.pivot(0, 0, 0));

        // Arms: skin with white sleeve cuffs.
        root.addChild("right_arm",
            ModelPartBuilder.create()
                .uv(40, 32).cuboid(-2, -2, -2, 4, 12, 4),
            ModelTransform.pivot(-5, 2, 0));

        root.addChild("left_arm",
            ModelPartBuilder.create()
                .uv(40, 32).cuboid(-2, -2, -2, 4, 12, 4),
            ModelTransform.pivot(5, 2, 0));

        // White skirt/shorts silhouette and legs.
        root.addChild("right_leg",
            ModelPartBuilder.create()
                .uv(0, 48).cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(-2, 12, 0));

        root.addChild("left_leg",
            ModelPartBuilder.create()
                .uv(0, 48).cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(2, 12, 0));

        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void setAngles(CompanionEntity entity, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        head.yaw = headYaw * 0.017453292F;
        head.pitch = headPitch * 0.017453292F;

        rightArm.pitch = MathHelper.cos(limbAngle * 0.6662F + MathHelper.PI)
            * 1.8F * limbDistance * 0.5F;
        leftArm.pitch = MathHelper.cos(limbAngle * 0.6662F)
            * 1.8F * limbDistance * 0.5F;

        rightLeg.pitch = MathHelper.cos(limbAngle * 0.6662F)
            * 1.35F * limbDistance;
        leftLeg.pitch = MathHelper.cos(limbAngle * 0.6662F + MathHelper.PI)
            * 1.35F * limbDistance;

        // Gentle idle motion.
        float idle = MathHelper.sin(animationProgress * 0.08F) * 0.035F;
        hairBack.roll = idle;
        hairFront.roll = -idle;

        if (entity.isSitting()) {
            rightLeg.pitch = -1.35F;
            leftLeg.pitch = -1.35F;
            rightArm.pitch = -0.45F;
            leftArm.pitch = -0.45F;
        }
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices,
                       int light, int overlay, int color) {
        root.render(matrices, vertices, light, overlay, color);
    }
}
