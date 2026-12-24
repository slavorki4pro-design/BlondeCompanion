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
import net.minecraft.util.math.Box;

import java.util.List;

public class BlondeCompanionClient implements ClientModInitializer {
    public static final EntityModelLayer COMPANION_LAYER = new EntityModelLayer(
        Identifier.of(BlondeCompanionMod.MOD_ID, "blonde_companion"),
        "main"
    );

    private static int cutsceneCameraTicks = 0;
    private static Perspective savedPerspective = null;
    private static boolean wasInAfkPov = false;

    public static void triggerThirdPersonCutscene(int ticks) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options != null) {
            if (cutsceneCameraTicks <= 0) {
                savedPerspective = client.options.getPerspective();
            }
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            cutsceneCameraTicks = ticks;
        }
    }

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(COMPANION_LAYER, CompanionModel::getTexturedModelData);
        EntityRendererRegistry.register(BlondeCompanionMod.COMPANION, CompanionRenderer::new);
        HandledScreens.register(BlondeCompanionMod.EQUIPMENT_HANDLER_TYPE, CompanionEquipmentScreen::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Возврат камеры после катсцены объятий/поглаживания
            if (cutsceneCameraTicks > 0) {
                cutsceneCameraTicks--;
                if (cutsceneCameraTicks == 0 && savedPerspective != null && client.options != null) {
                    client.options.setPerspective(savedPerspective);
                    savedPerspective = null;
                }
            }

            // Камера от первого лица Марго во время AFK-катсцены с зелёным iPhone
            if (client.player != null && client.world != null) {
                List<CompanionEntity> nearby = client.world.getEntitiesByClass(
                    CompanionEntity.class,
                    new Box(client.player.getBlockPos()).expand(12.0),
                    c -> c.isAlive() && c.getAfkPhoneScene() > 0
                );
                if (!nearby.isEmpty()) {
                    CompanionEntity margo = nearby.get(0);
                    if (client.getCameraEntity() != margo) {
                        client.setCameraEntity(margo);
                        wasInAfkPov = true;
                    }
                } else if (wasInAfkPov) {
                    client.setCameraEntity(client.player);
                    wasInAfkPov = false;
                }
            }
        });
    }
}
