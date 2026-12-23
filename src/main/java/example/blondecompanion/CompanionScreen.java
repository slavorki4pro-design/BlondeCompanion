package example.blondecompanion;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public class CompanionScreen extends Screen {
    private final CompanionEntity companion;
    private int bgLeft;
    private int bgTop;
    private final int bgWidth = 264;
    private final int bgHeight = 224;

    public CompanionScreen(CompanionEntity companion) {
        super(Text.literal("Меню Марго"));
        this.companion = companion;
    }

    @Override
    protected void init() {
        this.bgLeft = (this.width - this.bgWidth) / 2;
        this.bgTop = (this.height - this.bgHeight) / 2;

        // Top-right Chest button -> opens Split Loot & Equipment screen
        this.addDrawableChild(ButtonWidget.builder(Text.literal(""), btn -> {
            sendAction(6, 0);
        }).dimensions(bgLeft + bgWidth - 26, bgTop + 6, 20, 20).build());

        // Teleport to me button next to chest (useful with Remote Control!)
        this.addDrawableChild(ButtonWidget.builder(Text.literal("ТП ко мне"), btn -> {
            sendAction(9, 0);
            this.close();
        }).dimensions(bgLeft + bgWidth - 88, bgTop + 6, 58, 20).build());

        // Left column: 9 AI Modes (including Miner & Lumberjack)
        int modeY = bgTop + 28;
        for (CompanionMode mode : CompanionMode.values()) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal(mode.label), btn -> {
                sendAction(0, mode.id);
                this.close();
            }).dimensions(bgLeft + 10, modeY, 114, 18).build());
            modeY += 20;
        }

        // Right side: 3 Outfits
        String[] outfits = {"1. Полный наряд", "2. Топ и шорты", "3. Пляжный образ"};
        int outY = bgTop + 94;
        for (int i = 0; i < outfits.length; i++) {
            final int outfitId = i;
            this.addDrawableChild(ButtonWidget.builder(Text.literal(outfits[i]), btn -> {
                sendAction(1, outfitId);
                this.close();
            }).dimensions(bgLeft + 136, outY, 116, 18).build());
            outY += 20;
        }

        // Bottom-right: Cutscenes & Interactions
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Обнять ♥"), btn -> {
            sendAction(2, 0);
            this.close();
        }).dimensions(bgLeft + 136, bgTop + 162, 56, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Погладить"), btn -> {
            sendAction(3, 0);
            this.close();
        }).dimensions(bgLeft + 196, bgTop + 162, 56, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("На руках"), btn -> {
            sendAction(4, 0);
            this.close();
        }).dimensions(bgLeft + 136, bgTop + 184, 56, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Танец ♪"), btn -> {
            sendAction(5, 0);
            this.close();
        }).dimensions(bgLeft + 196, bgTop + 184, 56, 18).build());
    }

    private void sendAction(int type, int value) {
        ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), type, value));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        context.fill(bgLeft, bgTop, bgLeft + bgWidth, bgTop + bgHeight, 0xFFC6C6C6);
        context.drawBorder(bgLeft, bgTop, bgWidth, bgHeight, 0xFF373737);

        context.drawText(this.textRenderer, "Марго • " + companion.getEmotion().label, bgLeft + 10, bgTop + 11, 0xFF202020, false);

        int boxX1 = bgLeft + 164;
        int boxY1 = bgTop + 30;
        int boxX2 = bgLeft + 222;
        int boxY2 = bgTop + 88;
        context.fill(boxX1, boxY1, boxX2, boxY2, 0xFF1A1A1A);
        InventoryScreen.drawEntity(context, boxX1, boxY1, boxX2, boxY2, 25, 0.0625F, mouseX, mouseY, companion);

        super.render(context, mouseX, mouseY, delta);

        context.drawItem(new ItemStack(Items.CHEST), bgLeft + bgWidth - 24, bgTop + 8);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
