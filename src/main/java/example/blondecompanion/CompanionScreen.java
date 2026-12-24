package example.blondecompanion;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class CompanionScreen extends Screen {
    private final CompanionEntity companion;
    private int currentTab = 0;

    private static final String[] ORE_NAMES = {"Алмазы", "Изумруды", "Золото", "Железо", "Редстоун", "Лазурит", "Медь", "Уголь"};
    private static final String[] WOOD_NAMES = {"Дуб", "Берёза", "Ель", "Тропики", "Акация", "Тёмный дуб", "Вишня", "Мангровое"};
    private static final String[] CROP_NAMES = {"Пшеница", "Морковь", "Картофель", "Свекла"};

    public CompanionScreen(CompanionEntity companion) {
        super(Text.literal("Управление Марго"));
        this.companion = companion;
    }

    @Override
    protected void init() {
        this.clearChildren();
        int boxW = Math.min(this.width - 20, 440);
        int boxH = Math.min(this.height - 20, 250);
        int left = (this.width - boxW) / 2;
        int top = (this.height - boxH) / 2;

        String[] tabs = {"Главная", "Наряды", "Голые", "Позы", "Шахта", "Лес", "Ферма"};
        int tabW = 48;
        for (int i = 0; i < tabs.length; i++) {
            final int tabIdx = i;
            String label = (currentTab == i ? "§d[" + tabs[i] + "]" : tabs[i]);
            this.addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                this.currentTab = tabIdx;
                this.init();
            }).dimensions(left + 6 + i * (tabW + 2), top + 8, tabW, 18).build());
        }

        this.addDrawableChild(ButtonWidget.builder(Text.literal("ТП"), b -> sendAction(9, 0))
            .dimensions(left + boxW - 56, top + 8, 24, 18).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("§6[■]"), b -> {
            sendAction(7, 0);
            this.close();
        }).dimensions(left + boxW - 29, top + 8, 22, 18).build());

        if (currentTab == 0) {
            int col1X = left + 10;
            int y = top + 34;
            CompanionMode[] modes = CompanionMode.values();
            for (int i = 0; i < modes.length; i++) {
                final CompanionMode m = modes[i];
                boolean active = companion.getMode() == m;
                String title = (active ? "§a► " : "") + m.getLabel();
                this.addDrawableChild(ButtonWidget.builder(Text.literal(title), b -> {
                    sendAction(1, m.getId());
                    this.init();
                }).dimensions(col1X, y + i * 19, 108, 17).build());
            }

            int col2X = left + boxW - 148;
            int actY = top + 72;
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Обнять ♥"), b -> {
                sendAction(3, 0);
                BlondeCompanionClient.triggerThirdPersonCutscene(65);
                this.close();
            }).dimensions(col2X, actY, 66, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Погладить"), b -> {
                sendAction(4, 0);
                BlondeCompanionClient.triggerThirdPersonCutscene(65);
                this.close();
            }).dimensions(col2X + 70, actY, 68, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("На руках"), b -> {
                sendAction(5, 0);
                this.close();
            }).dimensions(col2X, actY + 24, 66, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Танец ♪"), b -> {
                sendAction(6, 0);
                this.close();
            }).dimensions(col2X + 70, actY + 24, 68, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("§e✔ Завершить задачу"), b -> {
                sendAction(13, 0);
                this.close();
            }).dimensions(col2X, actY + 52, 138, 22).build());

        } else if (currentTab == 1) {
            String[] outfits = {
                "1. Повседневный образ (свитер и юбка)",
                "2. Летний образ (топ и шорты)",
                "3. Пляжный образ (купальник)",
                "4. Новогодний образ (платье + 3D шапка Санты)"
            };
            int oy = top + 45;
            for (int i = 0; i < outfits.length; i++) {
                final int idx = i;
                boolean sel = companion.getOutfit() == idx;
                String label = (sel ? "§d★ " : "") + outfits[i];
                this.addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                    sendAction(2, idx);
                    this.init();
                }).dimensions(left + 145, oy + i * 28, boxW - 160, 22).build());
            }

        } else if (currentTab == 2) { // Голые
            String[] nudes = {
                "1. Полностью голая",
                "2. Голая (пляжный стиль)",
                "3. Голая (летний стиль)",
                "4. Голая (новогодний стиль)"
            };
            int oy = top + 45;
            for (int i = 0; i < nudes.length; i++) {
                final int idx = 4 + i; // outfits 4-7
                boolean sel = companion.getOutfit() == idx;
                String label = (sel ? "§d★ " : "") + nudes[i];
                this.addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                    sendAction(2, idx);
                    this.init();
                }).dimensions(left + 145, oy + i * 28, boxW - 160, 22).build());
            }

        } else if (currentTab == 3) { // Позы
            int oy = top + 42;
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Минет (на коленях)"), b -> {
                sendAction(20, CompanionEntity.SEX_BLOWJOB);
                this.init();
            }).dimensions(left + 145, oy, boxW - 160, 22).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Сиськотряс / Тиджоб"), b -> {
                sendAction(20, CompanionEntity.SEX_TITJOB);
                this.init();
            }).dimensions(left + 145, oy + 26, boxW - 160, 22).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Собачья поза (Doggy)"), b -> {
                sendAction(20, CompanionEntity.SEX_DOGGY);
                this.init();
            }).dimensions(left + 145, oy + 52, boxW - 160, 22).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("На спине (Миссионерская)"), b -> {
                sendAction(20, CompanionEntity.SEX_MISSIONARY);
                this.init();
            }).dimensions(left + 145, oy + 78, boxW - 160, 22).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("§cСбросить позу"), b -> {
                sendAction(20, 0);
                this.init();
            }).dimensions(left + 145, oy + 110, boxW - 160, 22).build());

        } else if (currentTab == 4) {
            int mask = companion.getOreFilter();
            for (int i = 0; i < ORE_NAMES.length; i++) {
                final int bit = i;
                boolean on = (mask & (1 << bit)) != 0;
                int bx = left + 145 + (i % 2) * 138;
                int by = top + 48 + (i / 2) * 26;
                String label = (on ? "§a[✔] " : "§7[ ] ") + ORE_NAMES[i];
                this.addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                    sendAction(10, bit);
                    this.init();
                }).dimensions(bx, by, 132, 20).build());
            }

        } else if (currentTab == 5) {
            int mask = companion.getWoodFilter();
            for (int i = 0; i < WOOD_NAMES.length; i++) {
                final int bit = i;
                boolean on = (mask & (1 << bit)) != 0;
                int bx = left + 145 + (i % 2) * 138;
                int by = top + 48 + (i / 2) * 26;
                String label = (on ? "§a[✔] " : "§7[ ] ") + WOOD_NAMES[i];
                this.addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                    sendAction(11, bit);
                    this.init();
                }).dimensions(bx, by, 132, 20).build());
            }

        } else if (currentTab == 6) {
            int mask = companion.getCropFilter();
            for (int i = 0; i < CROP_NAMES.length; i++) {
                final int bit = i;
                boolean on = (mask & (1 << bit)) != 0;
                int bx = left + 145;
                int by = top + 48 + i * 28;
                String label = (on ? "§a[✔] " : "§7[ ] ") + CROP_NAMES[i];
                this.addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                    sendAction(12, bit);
                    this.init();
                }).dimensions(bx, by, 180, 22).build());
            }
        }
    }

    private void sendAction(int type, int val) {
        ClientPlayNetworking.send(new CompanionActionPayload(companion.getId(), type, val));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        int boxW = Math.min(this.width - 20, 440);
        int boxH = Math.min(this.height - 20, 250);
        int left = (this.width - boxW) / 2;
        int top = (this.height - boxH) / 2;

        context.fill(left, top, left + boxW, top + boxH, 0xCC1E141C);
        context.drawBorder(left, top, boxW, boxH, 0xFFFF85B3);

        int previewX = (currentTab == 0) ? (left + 128) : (left + 14);
        int previewW = 115;
        int previewY = top + 34;
        int previewH = boxH - 44;
        context.fill(previewX, previewY, previewX + previewW, previewY + previewH, 0x88000000);
        InventoryScreen.drawEntity(
            context,
            previewX, previewY, previewX + previewW, previewY + previewH,
            52, 0.0625F,
            mouseX, mouseY,
            this.companion
        );

        if (currentTab == 0) {
            int barX = left + boxW - 148;
            int barY = top + 36;
            float hpRatio = Math.max(0.0F, Math.min(1.0F, companion.getHealth() / companion.getMaxHealth()));
            context.drawTextWithShadow(this.textRenderer, "HP: " + (int) companion.getHealth() + "/" + (int) companion.getMaxHealth(), barX, barY, 0xFFFF6688);
            context.fill(barX, barY + 10, barX + 138, barY + 15, 0xFF331111);
            context.fill(barX, barY + 10, barX + (int) (138 * hpRatio), barY + 15, 0xFFFF3355);

            int armor = companion.getArmor();
            float armRatio = Math.min(1.0F, armor / 20.0F);
            context.drawTextWithShadow(this.textRenderer, "Броня: " + armor, barX, barY + 18, 0xFF66CCFF);
            context.fill(barX, barY + 28, barX + 138, barY + 33, 0xFF112233);
            context.fill(barX, barY + 28, barX + (int) (138 * armRatio), barY + 33, 0xFF33AAFF);
        } else {
            String hint = switch (currentTab) {
                case 1 -> "Выберите наряд для Марго:";
                case 2 -> "Голые скины (аниме-стиль):";
                case 3 -> "Секс-позы (упрощённые анимации):";
                case 4 -> "Шахта (радиус 10 блоков, приоритет ценных руд):";
                case 5 -> "Лес (поиск деревьев по всей зоне):";
                default -> "Ферма (сбор только спелых грядок):";
            };
            context.drawTextWithShadow(this.textRenderer, hint, left + 145, top + 34, 0xFFFFB3D9);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
