package example.blondecompanion;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

public class CompanionEquipmentScreen extends HandledScreen<CompanionEquipmentScreenHandler> {
    public CompanionEquipmentScreen(CompanionEquipmentScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 220;
        this.backgroundHeight = 186;
        this.playerInventoryTitleX = 30;
        this.playerInventoryTitleY = 92;
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        int x = this.x;
        int y = this.y;

        // Soft Rose-Pink Margo Theme Frame
        ctx.fill(x - 2, y - 2, x + backgroundWidth + 2, y + backgroundHeight + 2, 0xFFD96B96);
        ctx.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xFFFFEBF2);
        ctx.fill(x + 2, y + 2, x + backgroundWidth - 2, y + 16, 0xFFF7B2CC);

        // Left section (Loot Backpack) & Right section (Armor + Hotbar)
        ctx.fill(x + 6, y + 18, x + 102, y + 86, 0xFFFAD4E2);
        ctx.fill(x + 114, y + 18, x + 214, y + 86, 0xFFFAD4E2);

        // Player Inventory panel
        ctx.fill(x + 26, y + 90, x + 194, y + 180, 0xFFF7C6D9);

        // Draw styled slot boxes around every slot
        for (Slot slot : this.handler.slots) {
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;
            ctx.fill(sx, sy, sx + 18, sy + 18, 0xFFC86D90);
            ctx.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFFFFF5F8);
        }
    }

    @Override
    protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        ctx.drawText(this.textRenderer, "♥ Рюкзак и экипировка Марго ♥", 8, 5, 0x6E1E3F, false);
        ctx.drawText(this.textRenderer, "Добыча (80% -> Сундук)", 8, 19, 0x8F2D56, false);
        ctx.drawText(this.textRenderer, "Броня и Инструменты", 116, 19, 0x8F2D56, false);
        ctx.drawText(this.textRenderer, this.playerInventoryTitle, this.playerInventoryTitleX, this.playerInventoryTitleY, 0x6E1E3F, false);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(ctx, mouseX, mouseY);
    }
}
