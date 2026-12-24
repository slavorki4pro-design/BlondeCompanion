package example.blondecompanion;

import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public class StarterEggGrant {
    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (!player.getCommandTags().contains("margo_starter_given")) {
            player.addCommandTag("margo_starter_given");
            player.getInventory().insertStack(new ItemStack(BlondeCompanionMod.CUTE_COMPANION_EGG));
        }
    }
}
