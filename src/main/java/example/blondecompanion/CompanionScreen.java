package example.blondecompanion;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class CompanionScreen extends Screen {
    private final CompanionEntity companion;
    private int activeTab = 0;

    private static final String[] ORES = {"Алмазы", "Изумруды", "Золото", "Железо", "Редстоун", "Лазурит", "Медь", "Уголь"};
    private static final String[] WOODS = {"Дуб", "Берёза", "Ель", "Тропики", "Акация", "Тёмный дуб", "Вишня", "Мангр"};
    private static final String[] CROPS = {"Пшеница", "Морковь", "Картофель", "Свекла"};

    public CompanionScreen(CompanionEntity companion) {
        super(Text.literal("Марго — Меню управления"));
        this.companion = companion;
    }

    @Override
    protected void init() {
        this.clearChildren();
        int w = Math.min(this.width - 16, 430);
        int h = Math.min(this.height - 16, 255);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;

        // Top tabs
        String[] tabs = {"Главное", "Шахта", "Лес", "Ферма"};
        for (int i = 0; i < tabs.length; i++) {
            final int tabIdx = i;
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal((activeTab == i ? "§d[" : "") + tabs[i] + (activeTab == i ? "]" : "")),
                    b -> { activeTab = tabIdx; this.init(); }
            ).dimensions(x + 8 + i * 68, y + 6, 64, 18).build());
        }

        // Backpack & Armor button
        this.addDrawableChild(ButtonWidget.builder(Text.literal("§6[Рюкзак/Броня]"), b -> {
            sendAction(6, 0);
            this.close();
        }).dimensions(x + w - 102, y + 6, 94, 18).build());

        int leftX = x + 105;
        int colW = (w - 115) / 2;

        if (activeTab == 0) {
            // 11 Modes in 2 columns (including WANDER!)
            CompanionMode[] modes = CompanionMode.values();
            for (int i = 0; i < modes.length; i++) {
                final int idx = i;
                int col = i % 2;
                int row = i / 2;
                boolean active = companion.getMode() == modes[i];
                this.addDrawableChild(ButtonWidget.builder(
                        Text.literal((active ? "§a✔ " : "") + modes[i].getLabel()),
                        b -> { sendAction(1, idx); this.init(); }
                ).dimensions(leftX + col * (colW + 4), y + 48 + row * 20, colW, 18).build());
            }

            // 4 Outfits (Full, Summer, Beach, New Year!)
            String[] outfits = {"Обычный", "Летний", "Пляжный", "Новый год"};
            int outW = (w - 120) / 4;
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                boolean active = companion.getOutfit() == i;
                this.addDrawableChild(ButtonWidget.builder(
                        Text.literal((active ? "§d★" : "") + outfits[i]),
                        b -> { sendAction(0, idx); this.init(); }
                ).dimensions(leftX + i * (outW + 2), y + 172, outW, 18).build());
            }

            // 4 Direct Actions
            int actW = (w - 120) / 4;
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Обнять ♥"), b -> { sendAction(2, 0); this.close(); }).dimensions(leftX, y + 194, actW, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Погладить"), b -> { sendAction(3, 0); this.close(); }).dimensions(leftX + actW + 2, y + 194, actW, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal(companion.isCarriedState() ? "Опустить" : "На руках"), b -> { sendAction(4, 0); this.close(); }).dimensions(leftX + (actW + 2) * 2, y + 194, actW, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Танец ♫"), b -> { sendAction(5, 0); this.close(); }).dimensions(leftX + (actW + 2) * 3, y + 194, actW, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("ТП ко мне"), b -> { sendAction(9, 0); this.close(); }).dimensions(x + 8, y + h - 26, 88, 18).build());

        } else if (activeTab == 1) {
            int mask = companion.getOreMask();
            for (int i = 0; i < ORES.length; i++) {
                final int bit = i;
                boolean on = (mask & (1 << i)) != 0;
                this.addDrawableChild(ButtonWidget.builder(
                        Text.literal((on ? "§a[✔] " : "§7[ ] ") + ORES[i]),
                        b -> { sendAction(10, bit); this.init(); }
                ).dimensions(leftX + (i % 2) * (colW + 4), y + 54 + (i / 2) * 24, colW, 20).build());
            }
        } else if (activeTab == 2) {
            int mask = companion.getWoodMask();
            for (int i = 0; i < WOODS.length; i++) {
                final int bit = i;
                boolean on = (mask & (1 << i)) != 0;
                this.addDrawableChild(ButtonWidget.builder(
                        Text.literal((on ? "§a[✔] " : "§7[ ] ") + WOODS[i]),
                        b -> { sendAction(11, bit); this.init(); }
                ).dimensions(leftX + (i % 2) * (colW + 4), y + 54 + (i / 2) * 24, colW, 20).build());
            }
        } else {
            int mask = companion.getCropMask();
            for (int i = 0; i < CROPS.length; i++) {
                final int bit = i;
                boolean on = (mask & (1 << i)) != 0;
                this.addDrawableChild(ButtonWidget.builder(
                        Text.literal((on ? "§a[✔] " : "§7[ ] ") + CROPS[i]),
                        b -> { sendAction(12, bit); this.init(); }
                ).dimensions(leftX + (i % 2) * (colW + 4), y + 54 + (i / 2) * 26, colW, 22).build());
            }
        }
    }

    private void sendAction(int type, int val) {
        ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), type, val));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        int w = Math.min(this.width - 16, 430);
        int h = Math.min(this.height - 16, 255);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;

        context.fill(x, y, x + w, y + h, 0xEE2B1624);
        context.drawBorder(x, y, w, h, 0xFFFF88B8);

        int hp = (int) Math.ceil(companion.getHealth());
        int maxHp = (int) Math.ceil(companion.getMaxHealth());
        int armor = companion.getArmor();
        context.drawTextWithShadow(this.textRenderer, "§c♥ HP: " + hp + "/" + maxHp, x + 10, y + 30, 0xFFFFFF);
        context.fill(x + 10, y + 40, x + 95, y + 45, 0xFF441111);
        context.fill(x + 10, y + 40, x + 10 + (int) (85.0f * hp / Math.max(1, maxHp)), y + 45, 0xFFFF4466);

        context.drawTextWithShadow(this.textRenderer, "§b🛡 Броня: " + armor, x + 10, y + 50, 0xFFFFFF);
        context.fill(x + 10, y + 60, x + 95, y + 65, 0xFF112244);
        context.fill(x + 10, y + 60, x + 10 + (int) (85.0f * Math.min(20, armor) / 20.0f), y + 65, 0xFF55BBFF);

        context.fill(x + 10, y + 70, x + 95, y + h - 32, 0x88160A12);
        InventoryScreen.drawEntity(context, x + 12, y + 72, x + 93, y + h - 34, 34, 0.0625F, mouseX, mouseY, companion);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
