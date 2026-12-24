package example.blondecompanion;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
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
        if (!world.isClient) {
            List<CompanionEntity> list = world.getEntitiesByClass(
                CompanionEntity.class,
                user.getBoundingBox().expand(14.0),
                CompanionEntity::isAlive
            );
            if (!list.isEmpty()) {
                CompanionEntity companion = list.get(0);
                if (companion.isDancing()) {
                    companion.stopCoupleDance();
                    user.sendMessage(Text.literal("Танец остановлен."), true);
                } else {
                                        if (user instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                        companion.startCoupleDance(sp);
                    }

                    world.playSound(null, user.getBlockPos(), BlondeCompanionMod.DANCE_MUSIC_EVENT, SoundCategory.RECORDS, 1.0f, 1.0f);
                    if (world instanceof ServerWorld sw) {
                        sw.spawnParticles(ParticleTypes.NOTE, companion.getX(), companion.getY() + 2.1, companion.getZ(), 10, 0.5, 0.3, 0.5, 0.1);
                    }
                    user.sendMessage(Text.literal("♪ Марго танцует для тебя! (ПКМ снова — остановить)"), true);
                }
            } else {
                user.sendMessage(Text.literal("Призови Марго рядом, чтобы станцевать!"), true);
            }
        }
        return TypedActionResult.success(stack, world.isClient());
    }
}
