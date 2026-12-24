package example.blondecompanion;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

import java.util.List;

public class BlondeCompanionClient implements ClientModInitializer {
    public static final EntityModelLayer COMPANION_LAYER =
        new EntityModelLayer(Identifier.of("blondecompanion", "companion"), "main");

    private Perspective savedPerspective = null;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(COMPANION_LAYER, CompanionModel::getTexturedModelData);
        EntityRendererRegistry.register(BlondeCompanionMod.COMPANION_ENTITY, CompanionRenderer::new);
        HandledScreens.register(BlondeCompanionMod.COMPANION_EQUIP_HANDLER, CompanionEquipmentScreen::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world == null || client.player == null) return;
            List<CompanionEntity> list = client.world.getEntitiesByClass(
                CompanionEntity.class,
                client.player.getBoundingBox().expand(8.0),
                c -> c.isAlive() && (c.getCutsceneType() > 0 || c.getAfkPhoneScene() > 0)
            );
            if (!list.isEmpty()) {
                if (savedPerspective == null) {
                    savedPerspective = client.options.getPerspective();
                }
                if (client.options.getPerspective() == Perspective.FIRST_PERSON) {
                    client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                }
            } else if (savedPerspective != null) {
                client.options.setPerspective(savedPerspective);
                savedPerspective = null;
            }
        });
    }
}
