package example.blondecompanion;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public class MargoPinkChestBlockEntity extends ChestBlockEntity {
    public MargoPinkChestBlockEntity(BlockPos pos, BlockState state) {
        super(BlondeCompanionMod.MARGO_PINK_CHEST_BE, pos, state);
    }

    @Override
    protected Text getContainerName() {
        return Text.literal("Розовый сундук Марго");
    }
}
