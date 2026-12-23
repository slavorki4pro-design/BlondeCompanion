package example.blondecompanion;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CompanionRenderer extends GeoEntityRenderer<CompanionEntity> {
    public CompanionRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new CompanionModel());
        this.shadowRadius = 0.4f;
    }
}
