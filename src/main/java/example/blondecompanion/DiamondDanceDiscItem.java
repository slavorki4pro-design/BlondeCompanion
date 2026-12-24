package example.blondecompanion;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

public class DiamondDanceDiscItem extends Item {
    public DiamondDanceDiscItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity sp) {
            List<CompanionEntity> list = world.getEntitiesByClass(
                CompanionEntity.class, user.getBoundingBox().expand(24.0), CompanionEntity::isAlive
            );
            if (!list.isEmpty()) {
                CompanionEntity companion = list.get(0);
                if (companion.isDancing()) {
                    companion.stopCoupleDance();
                    user.sendMessage(Text.literal("♪ Танец остановлен."), true);
                } else {
                    companion.startCoupleDance(sp);
                    world.playSound(null, companion.getBlockPos(), BlondeCompanionMod.DANCE_MUSIC_EVENT, SoundCategory.RECORDS, 1.0f, 1.0f);
                    user.sendMessage(Text.literal("♪ Включена музыка для парного танца с Марго!"), true);
                }
            } else {
                user.sendMessage(Text.literal("Рядом нет Марго для танца!"), true);
            }
        }
        return TypedActionResult.success(stack);
    }
}
