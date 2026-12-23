package example.blondecompanion;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public class CompanionScreen extends Screen {
    private final CompanionEntity companion;
    private int bgLeft;
    private int bgTop;
    private int bgWidth;
    private int bgHeight;

    public CompanionScreen(CompanionEntity companion) {
        super(Text.literal("Меню Марго"));
        this.companion = companion;
    }

    @Override
    protected void init() {
        // Nearly fullscreen adaptive panel
        this.bgWidth = Math.min(this.width - 24, 420);
        this.bgHeight = Math.min(this.height - 20, 260);
        this.bgLeft = (this.width - this.bgWidth) / 2;
        this.bgTop = (this.height - this.bgHeight) / 2;

        // Top-right Chest button -> opens Loot & Equipment screen
        this.addDrawableChild(ButtonWidget.builder(Text.literal(""), btn -> {
            sendAction(6, 0);
        }).dimensions(bgLeft + bgWidth - 28, bgTop + 8, 20, 20).build());

        // Teleport button
        this.addDrawableChild(ButtonWidget.builder(Text.literal("ТП ко мне"), btn -> {
            sendAction(9, 0);
            this.close();
        }).dimensions(bgLeft + bgWidth - 96, bgTop + 8, 64, 20).build());

        // Left column: 9 AI Modes
        int modeY = bgTop + 34;
        int btnStep = Math.max(20, (bgHeight - 44) / 9);
        for (CompanionMode mode : CompanionMode.values()) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal(mode.label), btn -> {
                sendAction(0, mode.id);
                this.close();
            }).dimensions(bgLeft + 12, modeY, 128, 18).build());
            modeY += btnStep;
        }

        // Right column: Outfits & Cutscene Interactions
        int rightX = bgLeft + bgWidth - 146;
        String[] outfits = {"1. Полный наряд", "2. Топ и шорты", "3. Пляжный образ"};
        int outY = bgTop + 72;
        for (int i = 0; i < outfits.length; i++) {
            final int outfitId = i;
            this.addDrawableChild(ButtonWidget.builder(Text.literal(outfits[i]), btn -> {
                sendAction(1, outfitId);
                this.close();
            }).dimensions(rightX, outY, 134, 18).build());
            outY += 21;
        }

        int actY = outY + 10;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Обнять ♥"), btn -> {
            sendAction(2, 0);
            this.close();
        }).dimensions(rightX, actY, 65, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Погладить"), btn -> {
            sendAction(3, 0);
            this.close();
        }).dimensions(rightX + 69, actY, 65, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("На руках"), btn -> {
            sendAction(4, 0);
            this.close();
        }).dimensions(rightX, actY + 24, 65, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Танец ♪"), btn -> {
            sendAction(5, 0);
            this.close();
        }).dimensions(rightX + 69, actY + 24, 65, 20).build());
    }

    private void sendAction(int type, int value) {
        ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), type, value));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        context.fill(bgLeft, bgTop, bgLeft + bgWidth, bgTop + bgHeight, 0xFFC6C6C6);
        context.drawBorder(bgLeft, bgTop, bgWidth, bgHeight, 0xFF373737);

        // Header title & emotion
        context.drawText(this.textRenderer, "Марго • Настроение: " + companion.getEmotion().label, bgLeft + 12, bgTop + 13, 0xFF202020, false);

        // Center panel: Large 3D Model preview
        int centerLeft = bgLeft + 148;
        int centerRight = bgLeft + bgWidth - 154;
        int boxY1 = bgTop + 34;
        int boxY2 = bgTop + bgHeight - 14;
        context.fill(centerLeft, boxY1, centerRight, boxY2, 0xFF1A1A1A);
        context.drawBorder(centerLeft, boxY1, centerRight - centerLeft, boxY2 - boxY1, 0xFF555555);
        int entityScale = Math.max(32, (boxY2 - boxY1) / 3);
        InventoryScreen.drawEntity(context, centerLeft, boxY1, centerRight, boxY2, entityScale, 0.0625F, mouseX, mouseY, companion);

        // Right-top stats: Health (HP) Bar & Armor Bar
        int statX = bgLeft + bgWidth - 146;
        float hp = companion.getHealth();
        float maxHp = companion.getMaxHealth();
        int hpWidth = (int) (134 * MathHelper.clamp(hp / maxHp, 0.0f, 1.0f));
        context.fill(statX, bgTop + 34, statX + 134, bgTop + 46, 0xFF4A1818);
        context.fill(statX, bgTop + 34, statX + hpWidth, bgTop + 46, 0xFFE53935);
        context.drawText(this.textRenderer, String.format("HP: %.0f / %.0f", hp, maxHp), statX + 4, bgTop + 36, 0xFFFFFFFF, true);

        int armor = companion.getArmor();
        int armorWidth = (int) (134 * MathHelper.clamp(armor / 20.0f, 0.0f, 1.0f));
        context.fill(statX, bgTop + 50, statX + 134, bgTop + 62, 0xFF222834);
        context.fill(statX, bgTop + 50, statX + armorWidth, bgTop + 62, 0xFF64B5F6);
        context.drawText(this.textRenderer, "Броня: " + armor + " / 20", statX + 4, bgTop + 52, 0xFFFFFFFF, true);

        super.render(context, mouseX, mouseY, delta);

        // Chest icon over top-right button
        context.drawItem(new ItemStack(Items.CHEST), bgLeft + bgWidth - 26, bgTop + 10);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
