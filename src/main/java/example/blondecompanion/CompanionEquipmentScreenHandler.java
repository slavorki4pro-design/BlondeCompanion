package example.blondecompanion;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

public class CompanionEquipmentScreenHandler extends ScreenHandler {
    private final Inventory companionInv;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public CompanionEquipmentScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(13));
    }

    public CompanionEquipmentScreenHandler(int syncId, PlayerInventory playerInventory, Inventory companionInv) {
        super(BlondeCompanionMod.COMPANION_EQUIP_HANDLER, syncId);
        this.companionInv = companionInv;
        checkSize(companionInv, 13);

        // Slots 0..3: Margo's 4 Armor slots
        for (int i = 0; i < 4; i++) {
            final EquipmentSlot eqSlot = ARMOR_SLOTS[i];
            this.addSlot(new Slot(companionInv, i, 8, 18 + i * 18) {
                @Override
                public int getMaxItemCount() { return 1; }
                @Override
                public boolean canInsert(ItemStack stack) {
                    return stack.getItem() instanceof ArmorItem armor && armor.getSlotType() == eqSlot;
                }
            });
        }

        // Slots 4..12: Margo's 9-slot Hotbar
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(companionInv, 4 + col, 8 + col * 18, 94));
        }

        // Player Inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 126 + row * 18));
            }
        }
        // Player Hotbar
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 184));
        }
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.companionInv.canPlayerUse(player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasStack()) {
            ItemStack original = slot.getStack();
            copy = original.copy();
            if (slotIndex < 13) {
                if (!this.insertItem(original, 13, 49, true)) return ItemStack.EMPTY;
            } else {
                if (!this.insertItem(original, 0, 13, false)) return ItemStack.EMPTY;
            }
            if (original.isEmpty()) slot.setStack(ItemStack.EMPTY);
            else slot.markDirty();
        }
        return copy;
    }
}
