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

public class DiamondDanceDiscItem extends Item {
    public DiamondDanceDiscItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity sp) {
            List<CompanionEntity> list = world.getEntitiesByClass(
                    CompanionEntity.class,
                    new Box(user.getBlockPos()).expand(24.0),
                    CompanionEntity::isAlive
            );
            if (!list.isEmpty()) {
                CompanionEntity companion = list.get(0);
                companion.startCoupleDance(sp);
                user.sendMessage(Text.literal(companion.isDancing() ? "§d♫ Марго начала танец!" : "§dТанец остановлен."), true);
            }
        }
        return TypedActionResult.success(stack);
    }
}
