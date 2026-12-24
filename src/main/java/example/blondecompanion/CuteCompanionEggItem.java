package example.blondecompanion;

import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public class CuteCompanionEggItem extends Item {
    public CuteCompanionEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getWorld() instanceof ServerWorld sw) {
            BlockPos pos = context.getBlockPos().offset(context.getSide());
            CompanionEntity margo = BlondeCompanionMod.COMPANION.spawn(sw, pos, SpawnReason.SPAWN_EGG);
            if (margo != null && context.getPlayer() != null) {
                margo.setOwnerUuid(context.getPlayer().getUuid());
                if (!context.getPlayer().isCreative()) context.getStack().decrement(1);
            }
        }
        return ActionResult.SUCCESS;
    }
}
