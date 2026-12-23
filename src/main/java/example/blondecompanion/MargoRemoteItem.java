package example.blondecompanion;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

public class MargoRemoteItem extends Item {
    public MargoRemoteItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient) {
            List<CompanionEntity> list = world.getEntitiesByClass(
                CompanionEntity.class,
                user.getBoundingBox().expand(96.0),
                CompanionEntity::isAlive
            );
            if (!list.isEmpty()) {
                BlondeCompanionClientHelper.openCompanionMenu(list.get(0));
            } else {
                user.sendMessage(Text.literal("Марго не найдена поблизости (попробуй Shift + ПКМ пультом)."), true);
            }
        } else if (user.isSneaking()) {
            // Shift + Right-Click teleports Margo to player from anywhere in loaded chunks
            List<CompanionEntity> list = world.getEntitiesByClass(
                CompanionEntity.class,
                user.getBoundingBox().expand(256.0),
                CompanionEntity::isAlive
            );
            if (!list.isEmpty()) {
                CompanionEntity margo = list.get(0);
                margo.teleportToOwner(user);
                user.sendMessage(Text.literal("<Марго> Я телепортировалась к тебе по пульту ♥"), true);
            }
        }
        return TypedActionResult.success(stack, world.isClient());
    }
}
