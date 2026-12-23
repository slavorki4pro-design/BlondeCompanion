
package example.blondecompanion;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

public class CompanionRenderer extends MobEntityRenderer<CompanionEntity, PlayerEntityModel<CompanionEntity>> {

    public CompanionRenderer(EntityRendererFactory.Context context) {
        super(
            context,
            new PlayerEntityModel<>(context.getPart(EntityModelLayers.PLAYER), false),
            0.5f
        );
    }

    @Override
    public Identifier getTexture(CompanionEntity entity) {
        return Identifier.of("blondecompanion", "textures/entity/companion.png");
    }
}
