package example.blondecompanion;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import java.util.List;

public class BlondeCompanionClient implements ClientModInitializer {
    public static final EntityModelLayer COMPANION_LAYER = new EntityModelLayer(Identifier.of("blondecompanion", "margo"), "main");
    private Perspective savedPerspective = null;
    private boolean inMargoPov = false;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(COMPANION_LAYER, CompanionModel::getTexturedModelData);
        EntityRendererRegistry.register(BlondeCompanionMod.COMPANION_ENTITY, CompanionRenderer::new);
        HandledScreens.register(BlondeCompanionMod.EQUIPMENT_HANDLER_TYPE, CompanionEquipmentScreen::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) return;
            List<CompanionEntity> list = client.world.getEntitiesByClass(CompanionEntity.class, client.player.getBoundingBox().expand(14.0), e -> true);
            CompanionEntity activeCutscene = null;
            CompanionEntity activeAfkPhone = null;

            for (CompanionEntity c : list) {
                if (c.getCutsceneType() > 0) activeCutscene = c;
                if (c.getAfkPhoneScene() > 0) activeAfkPhone = c;
            }

            if (activeAfkPhone != null) {
                if (!inMargoPov) {
                    if (savedPerspective == null) savedPerspective = client.options.getPerspective();
                    client.options.setPerspective(Perspective.FIRST_PERSON);
                    client.setCameraEntity(activeAfkPhone);
                    inMargoPov = true;
                }
            } else if (inMargoPov) {
                client.setCameraEntity(client.player);
                if (savedPerspective != null) {
                    client.options.setPerspective(savedPerspective);
                    savedPerspective = null;
                }
                inMargoPov = false;
            } else if (activeCutscene != null) {
                if (savedPerspective == null) {
                    savedPerspective = client.options.getPerspective();
                    client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
                }
                // Animate player's hands visibly hugging or stroking Margo's head!
                if (activeCutscene.getCutsceneType() == 1) {
                    // Hugging: both arms reach out gently
                    if (client.player.age % 10 == 0) {
                        client.player.swingHand(Hand.MAIN_HAND);
                        client.player.swingHand(Hand.OFF_HAND);
                    }
                } else if (activeCutscene.getCutsceneType() == 2) {
                    // Head patting: right hand strokes Margo's head smoothly
                    if (client.player.age % 8 == 0) {
                        client.player.swingHand(Hand.MAIN_HAND);
                    }
                }
            } else if (savedPerspective != null) {
                client.options.setPerspective(savedPerspective);
                savedPerspective = null;
            }
        });
    }
}
