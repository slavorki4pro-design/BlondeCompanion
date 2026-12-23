package example.blondecompanion;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public final class StarterEggGrant {
    private static final String STARTER_EGG_TAG = "blondecompanion_starter_egg_given";

    private StarterEggGrant() {}

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.player;

            // Entity command tags are saved with player data, so the egg is granted only once.
            if (!player.getCommandTags().contains(STARTER_EGG_TAG)) {
                ItemStack egg = new ItemStack(BlondeCompanionMod.COMPANION_EGG);

                if (!player.getInventory().insertStack(egg)) {
                    player.dropItem(egg, false);
                }

                player.addCommandTag(STARTER_EGG_TAG);
            }
        });
    }
}
