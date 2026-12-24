package example.blondecompanion;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

public class CompanionEquipmentScreenHandler extends ScreenHandler {
    private final Inventory inventory;

    public CompanionEquipmentScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(28));
    }

    public CompanionEquipmentScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
        super(BlondeCompanionMod.EQUIPMENT_HANDLER_TYPE, syncId);
        this.inventory = inventory;
        inventory.onOpen(playerInventory.player);

        // Left: 15 Loot slots (slots 0..14)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 5; col++) {
                this.addSlot(new Slot(inventory, col + row * 5, 8 + col * 18, 22 + row * 18));
            }
        }

        // Right top: 4 Armor slots (slots 15..18: Head, Chest, Legs, Feet) - accepts any ArmorItem cleanly!
        for (int i = 0; i < 4; i++) {
            final int armorIdx = i;
            this.addSlot(new Slot(inventory, 15 + i, 108 + i * 18, 22) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    if (stack.getItem() instanceof ArmorItem armor) {
                        return switch (armorIdx) {
                            case 0 -> armor.getType() == ArmorItem.Type.HELMET;
                            case 1 -> armor.getType() == ArmorItem.Type.CHESTPLATE;
                            case 2 -> armor.getType() == ArmorItem.Type.LEGGINGS;
                            case 3 -> armor.getType() == ArmorItem.Type.BOOTS;
                            default -> false;
                        };
                    }
                    return false;
                }
            });
        }

        // Right bottom: 9 Hotbar/Tool slots (slots 19..27)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, 19 + col, 8 + col * 18, 86));
        }

        // Player Inventory
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 120 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 178));
        }
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasStack()) {
            ItemStack original = slot.getStack();
            newStack = original.copy();
            if (slotIndex < 28) {
                if (!this.insertItem(original, 28, this.slots.size(), true)) return ItemStack.EMPTY;
            } else {
                if (!this.insertItem(original, 0, 28, false)) return ItemStack.EMPTY;
            }
            if (original.isEmpty()) slot.setStack(ItemStack.EMPTY);
            else slot.markDirty();
        }
        return newStack;
    }
}
