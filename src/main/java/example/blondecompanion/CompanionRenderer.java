
package example.blondecompanion;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class CompanionRenderer extends MobEntityRenderer<CompanionEntity, CompanionModel> {

    public CompanionRenderer(EntityRendererFactory.Context context) {
        super(context, new CompanionModel(), 0.4f);
    }

    @Override
    public Identifier getTexture(CompanionEntity entity) {
        return Identifier.of(
            "blondecompanion",
            "textures/entity/companion.png"
        );
    }
}
