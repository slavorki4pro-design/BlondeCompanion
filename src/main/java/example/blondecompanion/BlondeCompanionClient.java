package example.blondecompanion;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

import java.util.List;

public class BlondeCompanionClient implements ClientModInitializer {
    public static final EntityModelLayer COMPANION_LAYER =
        new EntityModelLayer(Identifier.of("blondecompanion", "companion"), "main");

    private static int cutsceneCamTicks = 0;
    private static Perspective savedPerspective = null;
    private static boolean viewingMargoPov = false;

    public static void triggerCutsceneCamera(int ticks) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null && savedPerspective == null) {
            savedPerspective = mc.options.getPerspective();
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        }
        cutsceneCamTicks = ticks;
    }

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(COMPANION_LAYER, CompanionModel::getTexturedModelData);
        EntityRendererRegistry.register(BlondeCompanionMod.COMPANION_ENTITY, CompanionRenderer::new);
        HandledScreens.register(BlondeCompanionMod.COMPANION_EQUIP_HANDLER, CompanionEquipmentScreen::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (cutsceneCamTicks > 0) {
                cutsceneCamTicks--;
                if (cutsceneCamTicks == 0 && savedPerspective != null && client.options != null) {
                    client.options.setPerspective(savedPerspective);
                    savedPerspective = null;
                }
            }

            // Switch camera to Margo's 1st-person POV ONLY during 5-minute AFK phone cutscene
            if (client.player != null && client.world != null) {
                List<CompanionEntity> activeAfk = client.world.getEntitiesByClass(
                    CompanionEntity.class, client.player.getBoundingBox().expand(16.0),
                    c -> c.isAlive() && c.getAfkPhoneScene() > 0
                );
                if (!activeAfk.isEmpty()) {
                    CompanionEntity margo = activeAfk.get(0);
                    if (client.getCameraEntity() != margo) {
                        if (savedPerspective == null) savedPerspective = client.options.getPerspective();
                        client.options.setPerspective(Perspective.FIRST_PERSON);
                        client.setCameraEntity(margo);
                        viewingMargoPov = true;
                    }
                } else if (viewingMargoPov) {
                    client.setCameraEntity(client.player);
                    if (savedPerspective != null && client.options != null) {
                        client.options.setPerspective(savedPerspective);
                        savedPerspective = null;
                    }
                    viewingMargoPov = false;
                }
            }
        });
    }
}
