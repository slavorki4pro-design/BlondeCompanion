package example.blondecompanion;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class CompanionScreen extends Screen {
    private final CompanionEntity companion;

    public CompanionScreen(CompanionEntity companion) {
        super(Text.literal("Меню девушки-компаньона"));
        this.companion = companion;
    }

    @Override
    protected void init() {
        int leftX = this.width / 2 - 155;
        int rightX = this.width / 2 + 5;
        int startY = 38;
        int btnW = 150;
        int btnH = 20;
        int gap = 23;

        // Left column: 7 AI Modes
        CompanionMode[] modes = CompanionMode.values();
        for (int i = 0; i < modes.length; i++) {
            final CompanionMode mode = modes[i];
            String prefix = (companion.getMode() == mode) ? "▶ " : "";
            addDrawableChild(ButtonWidget.builder(Text.literal(prefix + mode.label), b -> {
                sendAction(0, mode.id);
                this.close();
            }).dimensions(leftX, startY + i * gap, btnW, btnH).build());
        }

        // Right column: 3 Outfits + 4 Player Interactions
        String[] outfits = {"1. Повседневный наряд", "2. Летний топ и шорты", "3. Пляжный купальник"};
        for (int i = 0; i < outfits.length; i++) {
            final int outfitId = i;
            String prefix = (companion.getOutfit() == outfitId) ? "★ " : "";
            addDrawableChild(ButtonWidget.builder(Text.literal(prefix + outfits[i]), b -> {
                sendAction(1, outfitId);
                this.close();
            }).dimensions(rightX, startY + i * gap, btnW, btnH).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("♥ Обнять (мурлыкает)"), b -> {
            sendAction(2, 0);
            this.close();
        }).dimensions(rightX, startY + 3 * gap, btnW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("✿ Погладить по голове"), b -> {
            sendAction(3, 0);
            this.close();
        }).dimensions(rightX, startY + 4 * gap, btnW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("♛ Нести на руках"), b -> {
            sendAction(4, 0);
            this.close();
        }).dimensions(rightX, startY + 5 * gap, btnW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("♪ Танцевать вместе"), b -> {
            sendAction(5, 0);
            this.close();
        }).dimensions(rightX, startY + 6 * gap, btnW, btnH).build());
    }

    private void sendAction(int type, int value) {
        ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), type, value));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFF99CC);
        context.drawCenteredTextWithShadow(
            this.textRenderer,
            Text.literal("Эмоция: " + companion.getEmotion().label),
            this.width / 2,
            24,
            0xFFFFFF
        );
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
