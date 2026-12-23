package example.blondecompanion;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

public class BlondeCompanionClient implements ClientModInitializer {
    public static final EntityModelLayer COMPANION_LAYER =
        new EntityModelLayer(Identifier.of("blondecompanion", "companion"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(COMPANION_LAYER, CompanionModel::getTexturedModelData);
        EntityRendererRegistry.register(BlondeCompanionMod.COMPANION_ENTITY, CompanionRenderer::new);
    }
}
