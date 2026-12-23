package example.blondecompanion;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

public class CompanionEquipmentScreen extends HandledScreen<CompanionEquipmentScreenHandler> {
    public CompanionEquipmentScreen(CompanionEquipmentScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 176;
        this.backgroundHeight = 208;
        this.playerInventoryTitleY = 115;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = this.x;
        int y = this.y;
        context.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xFFC6C6C6);
        context.drawBorder(x, y, backgroundWidth, backgroundHeight, 0xFF373737);

        // Left: Loot backpack label & 3x5 slots
        context.drawText(this.textRenderer, "Добыча", x + 8, y + 7, 0xFF404040, false);
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 3; col++) {
                drawSlotBox(context, x + 7 + col * 18, y + 17 + row * 18);
            }
        }

        // Divider line
        context.fill(x + 66, y + 16, x + 68, y + 110, 0xFF707070);

        // Right: Armor (top) & Tool Hotbar (bottom)
        context.drawText(this.textRenderer, "Броня", x + 74, y + 17, 0xFF404040, false);
        for (int i = 0; i < 4; i++) {
            drawSlotBox(context, x + 73 + i * 18, y + 27);
        }
        context.drawText(this.textRenderer, "Инструменты", x + 74, y + 45, 0xFF404040, false);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                drawSlotBox(context, x + 73 + col * 18, y + 53 + row * 18);
            }
        }

        // Player Inventory
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(context, x + 7 + col * 18, y + 125 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotBox(context, x + 7 + col * 18, y + 183);
        }
    }

    private void drawSlotBox(DrawContext context, int sx, int sy) {
        context.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
        context.drawBorder(sx, sy, 18, 18, 0xFF373737);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
