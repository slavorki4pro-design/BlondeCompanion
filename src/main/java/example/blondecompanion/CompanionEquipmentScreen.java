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

        for (int i = 0; i < 4; i++) {
            drawSlotBox(context, x + 7, y + 17 + i * 18);
        }
        context.fill(x + 30, y + 17, x + 168, y + 88, 0xFF8B8B8B);
        context.drawText(this.textRenderer, "Броня Марго (слева)", x + 36, y + 24, 0xFFFFFFFF, false);
        context.drawText(this.textRenderer, "Хотбар Марго (ниже):", x + 36, y + 40, 0xFFFFFFFF, false);
        context.drawText(this.textRenderer, "Она сама выбирает", x + 36, y + 54, 0xFFE0E0E0, false);
        context.drawText(this.textRenderer, "меч или удочку!", x + 36, y + 66, 0xFFE0E0E0, false);

        for (int col = 0; col < 9; col++) {
            drawSlotBox(context, x + 7 + col * 18, y + 93);
        }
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
