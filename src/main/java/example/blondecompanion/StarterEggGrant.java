package example.blondecompanion;

import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;

public class StarterEggGrant {
    public static void grantIfFirstJoin(ServerPlayerEntity player) {
        if (player.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.PLAY_TIME)) < 20) {
            ItemStack egg = new ItemStack(BlondeCompanionMod.CUTE_EGG);
            if (!player.getInventory().contains(egg)) {
                player.getInventory().insertStack(egg);
            }
        }
    }
}
