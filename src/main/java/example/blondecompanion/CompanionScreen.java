package example.blondecompanion;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class CompanionScreen extends Screen {
    private final CompanionEntity companion;
    private int activeTab = 0; // 0=Main, 1=Mine, 2=Wood, 3=Farm

    private static final String[] ORE_NAMES = {"Алмазы", "Изумруды", "Золото", "Железо", "Редстоун", "Лазурит", "Медь", "Уголь"};
    private static final String[] WOOD_NAMES = {"Дуб", "Берёза", "Ель", "Тропич.", "Акация", "Тёмн. дуб", "Вишня", "Мангровое"};
    private static final String[] CROP_NAMES = {"Пшеница", "Морковь", "Картофель", "Свекла"};

    public CompanionScreen(CompanionEntity companion) {
        super(Text.literal("Марго"));
        this.companion = companion;
    }

    @Override
    protected void init() {
        this.clearChildren();
        int cx = this.width / 2;
        int cy = this.height / 2;
        int panelW = Math.min(this.width - 12, 410);
        int panelH = Math.min(this.height - 12, 248);
        int left = cx - panelW / 2;
        int top = cy - panelH / 2;

        // Top Tabs (Main | Mine | Wood | Farm)
        this.addDrawableChild(ButtonWidget.builder(Text.literal(activeTab == 0 ? "§d[Главная]" : "Главная"), b -> { activeTab = 0; init(); })
            .dimensions(left + 8, top + 20, 66, 18).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal(activeTab == 1 ? "§b[Шахта]" : "Шахта"), b -> { activeTab = 1; init(); })
            .dimensions(left + 78, top + 20, 58, 18).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal(activeTab == 2 ? "§a[Лес]" : "Лес"), b -> { activeTab = 2; init(); })
            .dimensions(left + 140, top + 20, 50, 18).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal(activeTab == 3 ? "§e[Ферма]" : "Ферма"), b -> { activeTab = 3; init(); })
            .dimensions(left + 194, top + 20, 58, 18).build());

        // Top-right TP & Backpack buttons
        this.addDrawableChild(ButtonWidget.builder(Text.literal("ТП ко мне"), b -> {
            ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 9, 0));
            this.close();
        }).dimensions(left + panelW - 94, top + 20, 64, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("§6🎒"), b -> {
            ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 7, 0));
        }).dimensions(left + panelW - 26, top + 20, 20, 18).build());

        if (activeTab == 0) {
            // Left: 10 Behavior Modes (2 columns x 5 rows)
            CompanionMode[] modes = CompanionMode.values();
            for (int i = 0; i < modes.length; i++) {
                CompanionMode mode = modes[i];
                int col = i % 2;
                int row = i / 2;
                boolean active = companion.getMode() == mode;
                String label = (active ? "§a✔ " : "") + mode.label;
                this.addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                    ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 1, mode.id));
                    init();
                }).dimensions(left + 8 + col * 68, top + 46 + row * 22, 65, 20).build());
            }

            // Right: 3 Outfits + Actions
            String[] outfits = {"1. Полный наряд", "2. Топ и шорты", "3. Пляжный образ"};
            for (int i = 0; i < outfits.length; i++) {
                final int idx = i;
                boolean active = companion.getOutfit() == idx;
                this.addDrawableChild(ButtonWidget.builder(Text.literal((active ? "§b✔ " : "") + outfits[i]), b -> {
                    ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 2, idx));
                    init();
                }).dimensions(left + panelW - 134, top + 72 + i * 21, 126, 19).build());
            }

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Обнять ♥"), b -> {
                ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 3, 0));
                BlondeCompanionClient.triggerCutsceneCamera(65);
                this.close();
            }).dimensions(left + panelW - 134, top + 140, 61, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Погладить"), b -> {
                ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 4, 0));
                BlondeCompanionClient.triggerCutsceneCamera(55);
                this.close();
            }).dimensions(left + panelW - 69, top + 140, 61, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("На руках"), b -> {
                ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 5, 0));
                this.close();
            }).dimensions(left + panelW - 134, top + 163, 61, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Танец ♪"), b -> {
                ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 6, 0));
                this.close();
            }).dimensions(left + panelW - 69, top + 163, 61, 20).build());

        } else if (activeTab == 1) {
            // Mining Multi-select Filter Tab (Radius 10)
            int mask = companion.getOreFilter();
            for (int i = 0; i < ORE_NAMES.length; i++) {
                final int bit = i;
                boolean on = (mask & (1 << bit)) != 0;
                int col = i % 2;
                int row = i / 2;
                this.addDrawableChild(ButtonWidget.builder(Text.literal((on ? "§a[✔] " : "§7[ ] ") + ORE_NAMES[i]), b -> {
                    ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 10, bit));
                    init();
                }).dimensions(left + 14 + col * 115, top + 64 + row * 24, 108, 21).build());
            }
            this.addDrawableChild(ButtonWidget.builder(Text.literal("§bЗапустить режим Шахтёра"), b -> {
                ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 1, CompanionMode.MINE.id));
                this.close();
            }).dimensions(left + 14, top + 170, 223, 22).build());

        } else if (activeTab == 2) {
            // Wood Multi-select Filter Tab (Unlimited/128 radius)
            int mask = companion.getWoodFilter();
            for (int i = 0; i < WOOD_NAMES.length; i++) {
                final int bit = i;
                boolean on = (mask & (1 << bit)) != 0;
                int col = i % 2;
                int row = i / 2;
                this.addDrawableChild(ButtonWidget.builder(Text.literal((on ? "§a[✔] " : "§7[ ] ") + WOOD_NAMES[i]), b -> {
                    ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 11, bit));
                    init();
                }).dimensions(left + 14 + col * 115, top + 64 + row * 24, 108, 21).build());
            }
            this.addDrawableChild(ButtonWidget.builder(Text.literal("§aЗапустить режим Лесоруба"), b -> {
                ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 1, CompanionMode.CHOP.id));
                this.close();
            }).dimensions(left + 14, top + 170, 223, 22).build());

        } else {
            // Farming Multi-select Filter Tab (Only fully mature crops)
            int mask = companion.getCropFilter();
            for (int i = 0; i < CROP_NAMES.length; i++) {
                final int bit = i;
                boolean on = (mask & (1 << bit)) != 0;
                int col = i % 2;
                int row = i / 2;
                this.addDrawableChild(ButtonWidget.builder(Text.literal((on ? "§a[✔] " : "§7[ ] ") + CROP_NAMES[i]), b -> {
                    ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 12, bit));
                    init();
                }).dimensions(left + 14 + col * 115, top + 64 + row * 24, 108, 21).build());
            }
            this.addDrawableChild(ButtonWidget.builder(Text.literal("§eЗапустить режим Фермера"), b -> {
                ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), 1, CompanionMode.FARM.id));
                this.close();
            }).dimensions(left + 14, top + 130, 223, 22).build());
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int panelW = Math.min(this.width - 12, 410);
        int panelH = Math.min(this.height - 12, 248);
        int left = cx - panelW / 2;
        int top = cy - panelH / 2;

        // Large Soft Pink Frame
        ctx.fill(left - 2, top - 2, left + panelW + 2, top + panelH + 2, 0xFFD96B96);
        ctx.fill(left, top, left + panelW, top + panelH, 0xEE2B1620);

        String title = "Марго ♥  |  Режим: " + companion.getMode().label + "  |  Эмоция: " + companion.getEmotion().label;
        ctx.drawTextWithShadow(this.textRenderer, title, left + 8, top + 6, 0xFFFFC2DA);

        // Preview Box on Right/Center
        int prevLeft = (activeTab == 0) ? (left + 148) : (left + panelW - 140);
        int prevRight = prevLeft + 120;
        ctx.fill(prevLeft, top + 44, prevRight, top + panelH - 12, 0xAA170B11);
        InventoryScreen.drawEntity(ctx, prevLeft + 6, top + 50, prevRight - 6, top + panelH - 18, 52, 0.0625f, mouseX, mouseY, this.companion);

        // HP & Armor Bars
        int barX = left + panelW - 134;
        float hp = companion.getHealth();
        float maxHp = companion.getMaxHealth();
        int hpW = (int) (126 * Math.min(1.0f, hp / maxHp));
        ctx.fill(barX, top + 44, barX + 126, top + 54, 0xFF3A1018);
        ctx.fill(barX, top + 44, barX + hpW, top + 54, 0xFFE63956);
        ctx.drawTextWithShadow(this.textRenderer, "HP: " + (int) hp + "/" + (int) maxHp, barX + 4, top + 45, 0xFFFFFFFF);

        int armor = companion.getArmor();
        int armorW = (int) (126 * Math.min(1.0f, armor / 20.0f));
        ctx.fill(barX, top + 57, barX + 126, top + 67, 0xFF12263A);
        ctx.fill(barX, top + 57, barX + armorW, top + 67, 0xFF3FA9F5);
        ctx.drawTextWithShadow(this.textRenderer, "Броня: " + armor + "/20", barX + 4, top + 58, 0xFFFFFFFF);

        if (activeTab == 1) {
            ctx.drawTextWithShadow(this.textRenderer, "§bВыбор руд (Радиус: 10 блоков):", left + 14, top + 48, 0xFFFFFFFF);
        } else if (activeTab == 2) {
            ctx.drawTextWithShadow(this.textRenderer, "§aВыбор деревьев (Радиус: Безлимит):", left + 14, top + 48, 0xFFFFFFFF);
        } else if (activeTab == 3) {
            ctx.drawTextWithShadow(this.textRenderer, "§eВыбор культур (Только спелые грядки):", left + 14, top + 48, 0xFFFFFFFF);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
