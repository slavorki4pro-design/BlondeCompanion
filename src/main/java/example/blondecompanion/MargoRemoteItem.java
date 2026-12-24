package example.blondecompanion;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;

public class MargoRemoteItem extends Item {
    public MargoRemoteItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        List<CompanionEntity> list = world.getEntitiesByClass(
                CompanionEntity.class,
                new Box(user.getBlockPos()).expand(96.0),
                CompanionEntity::isAlive
        );
        if (list.isEmpty()) {
            if (!world.isClient) {
                user.sendMessage(Text.literal("§d[Пульт] Марго не найдена поблизости."), true);
            }
            return TypedActionResult.fail(stack);
        }

        CompanionEntity margo = list.get(0);
        if (world.isClient) {
            if (!user.isSneaking()) {
                BlondeCompanionClientHelper.openCompanionMenu(margo);
            }
        } else if (user.isSneaking() && user instanceof ServerPlayerEntity sp) {
            margo.handleMenuAction(sp, 9, 0);
        }
        return TypedActionResult.success(stack);
    }
}
