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
        this(syncId, playerInventory, new SimpleInventory(28));
    }

    public CompanionEquipmentScreenHandler(int syncId, PlayerInventory playerInventory, Inventory companionInv) {
        super(BlondeCompanionMod.COMPANION_EQUIP_HANDLER, syncId);
        this.companionInv = companionInv;
        checkSize(companionInv, 28);

        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(companionInv, col + row * 3, 8 + col * 18, 18 + row * 18));
            }
        }
        for (int i = 0; i < 4; i++) {
            final EquipmentSlot eqSlot = ARMOR_SLOTS[i];
            this.addSlot(new Slot(companionInv, 15 + i, 74 + i * 18, 28) {
                @Override public int getMaxItemCount() { return 1; }
                @Override public boolean canInsert(ItemStack stack) {
                    return stack.getItem() instanceof ArmorItem armor && armor.getSlotType() == eqSlot;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(companionInv, 19 + col + row * 3, 74 + col * 18, 54 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 126 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 184));
        }
    }

    @Override public boolean canUse(PlayerEntity player) { return this.companionInv.canPlayerUse(player); }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasStack()) {
            ItemStack original = slot.getStack();
            copy = original.copy();
            if (slotIndex < 28) {
                if (!this.insertItem(original, 28, 64, true)) return ItemStack.EMPTY;
            } else {
                if (!this.insertItem(original, 15, 28, false)) {
                    if (!this.insertItem(original, 0, 15, false)) return ItemStack.EMPTY;
                }
            }
            if (original.isEmpty()) slot.setStack(ItemStack.EMPTY);
            else slot.markDirty();
        }
        return copy;
    }
}
