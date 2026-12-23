
package example.blondecompanion;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

public class CompanionModel extends EntityModel<CompanionEntity> {

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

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
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        // Голова
        root.addChild("head",
            ModelPartBuilder.create()
                .uv(0, 0)
                .cuboid(-4, -8, -4, 8, 8, 8)
                // Волосы сверху
                .uv(32, 0)
                .cuboid(-4.5f, -8.5f, -4.5f, 9, 3, 9)
                // Длинные волосы сзади
                .uv(0, 32)
                .cuboid(-4, -5, 3, 8, 10, 2)
                // Боковые пряди
                .uv(24, 32)
                .cuboid(-4.5f, -5, -2, 1.5f, 9, 4)
                .uv(36, 32)
                .cuboid(3, -5, -2, 1.5f, 9, 4),
            ModelTransform.pivot(0, 0, 0)
        );

        // Корпус и одежда
        root.addChild("body",
            ModelPartBuilder.create()
                .uv(16, 16)
                .cuboid(-4, 0, -2, 8, 12, 4)
                .uv(40, 16)
                .cuboid(-4.5f, 1, -2.5f, 9, 7, 5),
            ModelTransform.pivot(0, 0, 0)
        );

        // Правая рука
        root.addChild("right_arm",
            ModelPartBuilder.create()
                .uv(40, 32)
                .cuboid(-2, -2, -2, 4, 12, 4),
            ModelTransform.pivot(-5, 2, 0)
        );

        // Левая рука
        root.addChild("left_arm",
            ModelPartBuilder.create()
                .uv(40, 32)
                .cuboid(-2, -2, -2, 4, 12, 4),
            ModelTransform.pivot(5, 2, 0)
        );

        // Правая нога
        root.addChild("right_leg",
            ModelPartBuilder.create()
                .uv(0, 48)
                .cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(-2, 12, 0)
        );

        // Левая нога
        root.addChild("left_leg",
            ModelPartBuilder.create()
                .uv(0, 48)
                .cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(2, 12, 0)
        );

        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void setAngles(
        CompanionEntity entity,
        float limbAngle,
        float limbDistance,
        float animationProgress,
        float headYaw,
        float headPitch
    ) {
        head.yaw = headYaw * 0.017453292F;
        head.pitch = headPitch * 0.017453292F;

        rightArm.pitch = MathHelper.cos(limbAngle * 0.6662F + MathHelper.PI)
            * 2.0F * limbDistance * 0.5F;
        leftArm.pitch = MathHelper.cos(limbAngle * 0.6662F)
            * 2.0F * limbDistance * 0.5F;

        rightLeg.pitch = MathHelper.cos(limbAngle * 0.6662F)
            * 1.4F * limbDistance;
        leftLeg.pitch = MathHelper.cos(limbAngle * 0.6662F + MathHelper.PI)
            * 1.4F * limbDistance;

        if (entity.isSitting()) {
            rightLeg.pitch = -1.4F;
            leftLeg.pitch = -1.4F;
            rightArm.pitch = -0.5F;
            leftArm.pitch = -0.5F;
        }
    }

    @Override
    public void render(
        MatrixStack matrices,
        VertexConsumer vertices,
        int light,
        int overlay,
        int color
    ) {
        root.render(matrices, vertices, light, overlay, color);
    }
}
