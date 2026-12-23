package example.blondecompanion;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class StarterEggGrant {
    private StarterEggGrant() {}
    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.player;
            // Persistent player data prevents a second egg on later logins.
            var data = player.getAttachedOrCreate(Identifier.of("blondecompanion", "starter_egg_given"));
            // This project uses vanilla persistent NBT as the durable guard.
            var nbt = player.getPersistentData();
            if (!nbt.getBoolean("blondecompanion_starter_egg_given")) {
                if (!player.getInventory().insertStack(new ItemStack(BlondeCompanionMod.COMPANION_EGG))) {
                    player.dropItem(new ItemStack(BlondeCompanionMod.COMPANION_EGG), false);
                }
                nbt.putBoolean("blondecompanion_starter_egg_given", true);
            }
        });
    }
}
