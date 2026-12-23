package example.blondecompanion;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

public class CompanionRenderer extends MobEntityRenderer<CompanionEntity, CompanionModel> {
    public CompanionRenderer(EntityRendererFactory.Context context) {
        // false = classic Steve arms; change to true for Alex arms.
        super(context, new CompanionModel(context.getPart(EntityModelLayers.PLAYER), false), 0.4f);
    }

    @Override
    public Identifier getTexture(CompanionEntity entity) {
        return Identifier.of("blondecompanion", "textures/entity/companion.png");
    }
}
