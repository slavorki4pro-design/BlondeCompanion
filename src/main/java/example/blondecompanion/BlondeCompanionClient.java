package example.blondecompanion;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

import java.util.List;

public class BlondeCompanionClient implements ClientModInitializer {
    public static final EntityModelLayer COMPANION_LAYER =
        new EntityModelLayer(Identifier.of("blondecompanion", "companion"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(COMPANION_LAYER, CompanionModel::getTexturedModelData);
        EntityRendererRegistry.register(BlondeCompanionMod.COMPANION_ENTITY, CompanionRenderer::new);
        HandledScreens.register(BlondeCompanionMod.COMPANION_EQUIP_HANDLER, CompanionEquipmentScreen::new);

        // Intercept clickable chat replies [Дать] / [Не сейчас] for tool requests
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            if ("say MargoToolYes".equals(command) || "say MargoToolNo".equals(command)) {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.world != null && client.player != null) {
                    List<CompanionEntity> list = client.world.getEntitiesByClass(
                        CompanionEntity.class,
                        client.player.getBoundingBox().expand(16.0),
                        CompanionEntity::isAlive
                    );
                    if (!list.isEmpty()) {
                        int action = "say MargoToolYes".equals(command) ? 7 : 8;
                        ClientPlayNetworking.send(new CompanionActionPayload(list.get(0).getId(), action, 0));
                    }
                }
                return false;
            }
            return true;
        });
    }
}
