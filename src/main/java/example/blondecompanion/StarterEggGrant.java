package example.blondecompanion;

import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;

public class StarterEggGrant {
    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (player.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.PLAY_TIME)) < 40) {
            ItemStack egg = new ItemStack(BlondeCompanionMod.CUTE_COMPANION_EGG);
            if (!player.getInventory().contains(egg)) {
                player.getInventory().offerOrDrop(egg);
                player.sendMessage(Text.literal("♥ Вы получили Мимишное сердечко призыва Марго!"), false);
            }
        }
    }
}
