package example.blondecompanion;

import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public class CuteCompanionEggItem extends Item {
    public CuteCompanionEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!(context.getWorld() instanceof ServerWorld serverWorld)) {
            return ActionResult.SUCCESS;
        }
        BlockPos pos = context.getBlockPos().offset(context.getSide());
        CompanionEntity companion = BlondeCompanionMod.COMPANION_ENTITY.spawn(serverWorld, pos, SpawnReason.SPAWN_EGG);
        if (companion != null) {
            companion.setCustomName(Text.literal("Марго"));
            companion.setCustomNameVisible(true);
            if (context.getPlayer() != null) {
                companion.setOwnerUuid(context.getPlayer().getUuid());
                context.getPlayer().sendMessage(Text.literal("<Марго> Привет! Я теперь всегда буду рядом ♥"), true);
            }
            serverWorld.playSound(null, pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1.0f, 1.3f);
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().creativeMode) {
                context.getStack().decrement(1);
            }
        }
        return ActionResult.CONSUME;
    }
}
