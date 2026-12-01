package com.hs1n.lifeXp_challenge.client.gui;

import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;*/
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Стартовый экран выбора пресета для одиночного мира (Integrated Server).
 * Показывает карточку рекомендованного пресета (vanilla_plus) с кнопками
 * «Выбрать» и «Другие шаблоны» (переход в карусель PresetSelectionScreen с возможностью вернуться).
 */
public class SingleplayerPresetScreen extends Screen {

    private static final String RECOMMENDED_PRESET_ID = "vanilla_plus";

    private static final int CARD_WIDTH = 320;
    private static final int CARD_HEIGHT = 200;

    // ARGB константы в стиле PresetSelectionScreen
    private static final int COLOR_BG_GRADIENT_TOP = 0x90000000;
    private static final int COLOR_BG_GRADIENT_BOTTOM = 0xC0000000;
    private static final int COLOR_CARD_BG = 0xE0121216;
    private static final int COLOR_CARD_BORDER = 0xFF4A4D59;
    private static final int COLOR_SEPARATOR = 0xFF3A3D48;

    private static final int COLOR_TITLE = 0xFFFFFFFF;
    private static final int COLOR_SUBTITLE = 0xFFAAAAAA;
    private static final int COLOR_ACCENT = 0xFF55FF55;
    private static final int COLOR_BADGE = 0xFF55E2E9;
    private static final int COLOR_DESCRIPTION = 0xFFCCCCCC;
    private static final int COLOR_MODIFIERS_HEADER = 0xFFFFFF55;
    private static final int COLOR_STATS = 0xFFEEEEEE;

    public SingleplayerPresetScreen() {
        super(Component.translatable("lifexp.gui.sp_preset.title"));
    }

    private static void showScreen(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
//? if >= 26.1 {
        mc.setScreenAndShow(screen);
//?} else {
      /*mc.setScreen(screen);*/
//?}
    }

    @Override
    protected void init() {
        super.init();

        int cardX = (this.width - CARD_WIDTH) / 2;
        int cardY = (this.height - CARD_HEIGHT) / 2 + 10;
        int buttonY = cardY + CARD_HEIGHT - 32;
        int halfWidth = (CARD_WIDTH - 40) / 2;

        // Кнопка «Выбрать» — применяет рекомендованный пресет (vanilla_plus)
        this.addRenderableWidget(
                Button.builder(Component.translatable("lifexp.gui.sp_preset.select").withStyle(ChatFormatting.BOLD), btn -> {
                    LifeXpNetworking.sendChoosePreset(RECOMMENDED_PRESET_ID);
                    this.onClose();
                }).bounds(cardX + 16, buttonY, halfWidth, 20).build()
        );

        // Кнопка «Другие шаблоны» — открывает карусель PresetSelectionScreen с возвратом сюда
        this.addRenderableWidget(
                Button.builder(Component.translatable("lifexp.gui.sp_preset.other"), btn -> {
                    showScreen(new PresetSelectionScreen(this));
                }).bounds(cardX + 24 + halfWidth, buttonY, halfWidth, 20).build()
        );
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

//? if >= 26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, COLOR_BG_GRADIENT_TOP, COLOR_BG_GRADIENT_BOTTOM);

        int cardX = (this.width - CARD_WIDTH) / 2;
        int cardY = (this.height - CARD_HEIGHT) / 2 + 10;

        guiGraphics.fill(cardX, cardY, cardX + CARD_WIDTH, cardY + CARD_HEIGHT, COLOR_CARD_BG);
        guiGraphics.outline(cardX, cardY, CARD_WIDTH, CARD_HEIGHT, COLOR_CARD_BORDER);

        guiGraphics.nextStratum();

        guiGraphics.centeredText(this.font,
                Component.translatable("lifexp.gui.sp_preset.title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                this.width / 2, cardY - 24, COLOR_TITLE);
        guiGraphics.centeredText(this.font,
                Component.translatable("lifexp.gui.sp_preset.subtitle").withStyle(ChatFormatting.GRAY),
                this.width / 2, cardY - 12, COLOR_SUBTITLE);

        guiGraphics.centeredText(this.font,
                Component.translatable("lifexp.config.preset.vanilla_plus"),
                this.width / 2, cardY + 12, COLOR_ACCENT);

        guiGraphics.centeredText(this.font,
                Component.translatable("lifexp.gui.sp_preset.badge_recommended"),
                this.width / 2, cardY + 26, COLOR_BADGE);

        guiGraphics.fill(cardX + 16, cardY + 38, cardX + CARD_WIDTH - 16, cardY + 39, COLOR_SEPARATOR);

        guiGraphics.textWithWordWrap(this.font,
                Component.translatable("lifexp.config.preset.vanilla_plus.desc"),
                cardX + 20, cardY + 46, CARD_WIDTH - 40, COLOR_DESCRIPTION);

        guiGraphics.text(this.font,
                Component.translatable("lifexp.gui.preset.modifiers_header").withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE),
                cardX + 20, cardY + 86, COLOR_MODIFIERS_HEADER);
        guiGraphics.textWithWordWrap(this.font,
                Component.translatable("lifexp.gui.preset.vanilla_plus.stats"),
                cardX + 20, cardY + 100, CARD_WIDTH - 40, COLOR_STATS);

        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
    }
//?} else {
  /*@Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, COLOR_BG_GRADIENT_TOP, COLOR_BG_GRADIENT_BOTTOM);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        int cardX = (this.width - CARD_WIDTH) / 2;
        int cardY = (this.height - CARD_HEIGHT) / 2 + 10;

        guiGraphics.fill(cardX, cardY, cardX + CARD_WIDTH, cardY + CARD_HEIGHT, COLOR_CARD_BG);
        guiGraphics.renderOutline(cardX, cardY, CARD_WIDTH, CARD_HEIGHT, COLOR_CARD_BORDER);

        guiGraphics.drawCenteredString(this.font,
                Component.translatable("lifexp.gui.sp_preset.title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                this.width / 2, cardY - 24, COLOR_TITLE);
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("lifexp.gui.sp_preset.subtitle").withStyle(ChatFormatting.GRAY),
                this.width / 2, cardY - 12, COLOR_SUBTITLE);

        guiGraphics.drawCenteredString(this.font,
                Component.translatable("lifexp.config.preset.vanilla_plus"),
                this.width / 2, cardY + 12, COLOR_ACCENT);

        guiGraphics.drawCenteredString(this.font,
                Component.translatable("lifexp.gui.sp_preset.badge_recommended"),
                this.width / 2, cardY + 26, COLOR_BADGE);

        guiGraphics.fill(cardX + 16, cardY + 38, cardX + CARD_WIDTH - 16, cardY + 39, COLOR_SEPARATOR);

        guiGraphics.drawWordWrap(this.font,
                Component.translatable("lifexp.config.preset.vanilla_plus.desc"),
                cardX + 20, cardY + 46, CARD_WIDTH - 40, COLOR_DESCRIPTION);

        guiGraphics.drawString(this.font,
                Component.translatable("lifexp.gui.preset.modifiers_header").withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE),
                cardX + 20, cardY + 86, COLOR_MODIFIERS_HEADER);
        guiGraphics.drawWordWrap(this.font,
                Component.translatable("lifexp.gui.preset.vanilla_plus.stats"),
                cardX + 20, cardY + 100, CARD_WIDTH - 40, COLOR_STATS);
    }*/
//?}
}
