package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.client.fishing.osu.OsuArenaRenderer;
import com.hs1n.lifeXp_challenge.client.fishing.osu.OsuSessionController;
import com.hs1n.lifeXp_challenge.client.fishing.osu.OsuVisualConfigSnapshot;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.fishing.OsuPatternGenerator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import com.mojang.blaze3d.platform.InputConstants;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;*/
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * Экран режима «osu! Circles» (упрощённые osu! Hit Circles).
 * Поддерживает гибридное управление: наведение курсора + ЛКМ/ПКМ или клавиши Z/X (и опционально D/F).
 */
public class OsuFishingScreen extends Screen implements ActiveFishingScreen {

    private enum Phase {
        PLAYING,
        AWAITING_RESULT,
        SHOWING_RESULT
    }

    private final FishingMinigamePayloads.StartFishingMinigamePayload startPayload;
    private final OsuPatternGenerator.GeneratedOsuPattern pattern;
    private final FishingCatchTier tier;
    private final int countdownMs;

    private final OsuVisualConfigSnapshot visualCfg;
    private final InputConstants.Key primaryKey;
    private final InputConstants.Key secondaryKey;
    private final OsuSessionController controller;
    private final Set<InputConstants.Key> heldTriggerKeys = new HashSet<>();

    private double cursorX = -1000.0;
    private double cursorY = -1000.0;

    private Phase phase = Phase.PLAYING;
    private boolean abortSent = false;
    private boolean serverAborted = false;

    private long waitingResultSinceMs = 0L;
    private long resultShownAtMs = 0L;
    private FishingMinigamePayloads.FishingMinigameResultPayload serverResult = null;
    private Button closeResultButton = null;

    public OsuFishingScreen(FishingMinigamePayloads.StartFishingMinigamePayload payload) {
        super(Component.translatable("lifexp.fishing.mode.osu_circles"));
        this.startPayload = payload;
        this.pattern = OsuPatternGenerator.generate(payload.seed(), payload.patternParams());
        this.tier = FishingCatchTier.fromOrdinal(payload.tierOrdinal());
        this.countdownMs = Math.max(0, payload.countdownMs());

        this.visualCfg = OsuVisualConfigSnapshot.capture(LifeXpConfig.INSTANCE.getFishing());
        this.primaryKey = parseConfigKey(visualCfg.keyPrimary(), "key.keyboard.z");
        this.secondaryKey = parseConfigKey(visualCfg.keySecondary(), "key.keyboard.x");
        this.controller = new OsuSessionController(payload, pattern, countdownMs, visualCfg);
    }

    private static InputConstants.Key parseConfigKey(String keyName, String fallback) {
        try {
            InputConstants.Key k = InputConstants.getKey(keyName);
            if (k != InputConstants.UNKNOWN) return k;
        } catch (IllegalArgumentException ignored) {
        }
        try {
            return InputConstants.getKey(fallback);
        } catch (IllegalArgumentException ignored) {
            return InputConstants.UNKNOWN;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    public void onClose() {
        sendAbortIfNeeded();
        super.onClose();
    }

    @Override
    public void removed() {
        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.clearActiveFishingScreen(this);
        sendAbortIfNeeded();
        super.removed();
    }

    private void sendAbortIfNeeded() {
        if (phase == Phase.PLAYING && !abortSent && !serverAborted) {
            abortSent = true;
            LifeXpNetworking.sendFishingAbort(startPayload.sessionId());
        }
    }

    @Override
    public void handleServerAbort(long sessionId) {
        if (sessionId != startPayload.sessionId()) return;
        serverAborted = true;
        abortSent = true;
        super.onClose();
    }

    @Override
    public void applyServerResult(FishingMinigamePayloads.FishingMinigameResultPayload result) {
        if (result == null || result.sessionId() != startPayload.sessionId()) return;
        this.serverResult = result;
        this.phase = Phase.SHOWING_RESULT;
        this.resultShownAtMs = System.currentTimeMillis();

        FishingMinigameValidator.FishingOutcome outcome =
                FishingMinigameValidator.FishingOutcome.fromOrdinal(result.outcomeOrdinal());
        FishingSoundPlayer.playOutcome(outcome, startPayload.timbreName());

        addCloseButtonForResult();
    }

    private void addCloseButtonForResult() {
        if (closeResultButton != null) return;
        int cardW = 240;
        int cardH = 156;
        int cardX = (this.width - cardW) / 2;
        int cardY = (this.height - cardH) / 2;
        closeResultButton = this.addRenderableWidget(
                Button.builder(Component.translatable("lifexp.fishing.result.close"), btn -> super.onClose())
                        .bounds(cardX + (cardW - 110) / 2, cardY + cardH - 28, 110, 20)
                        .build()
        );
    }

    @Override
    protected void init() {
        super.init();
        if (phase == Phase.SHOWING_RESULT) {
            closeResultButton = null;
            addCloseButtonForResult();
        }
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        this.cursorX = mouseX;
        this.cursorY = mouseY;
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public void tick() {
        super.tick();
        if (phase == Phase.PLAYING) {
            stepPlayback();
        } else if (phase == Phase.AWAITING_RESULT) {
            if (System.currentTimeMillis() - waitingResultSinceMs > 6000L) {
                super.onClose();
            }
        } else if (phase == Phase.SHOWING_RESULT) {
            if (System.currentTimeMillis() - resultShownAtMs > FishingMinigameScreen.RESULT_AUTO_CLOSE_MS) {
                super.onClose();
            }
        }
    }

    private void stepPlayback() {
        if (controller.updatePlayback(this.width, this.height)) {
            int patternElapsedMs = controller.getTotalElapsedMs() - countdownMs;
            phase = Phase.AWAITING_RESULT;
            waitingResultSinceMs = System.currentTimeMillis();
            LifeXpNetworking.sendFishingFinish(startPayload.sessionId(), patternElapsedMs, controller.getRecordedInputs());
        }
    }

    private boolean isOsuKeyboardTrigger(InputConstants.Key pressed, int keyCode, boolean matchesPianoDF) {
        if (pressed != InputConstants.UNKNOWN && (pressed.equals(primaryKey) || pressed.equals(secondaryKey))) {
            return true;
        }
        if (visualCfg.allowPianoKeys()) {
            if (matchesPianoDF || keyCode == InputConstants.KEY_D || keyCode == InputConstants.KEY_F) {
                return true;
            }
        }
        return false;
    }

    private void renderFrame(FishingDrawCanvas canvas, int mouseX, int mouseY) {
        this.cursorX = mouseX;
        this.cursorY = mouseY;
        if (phase == Phase.PLAYING) {
            stepPlayback();
        }
        if (phase == Phase.SHOWING_RESULT && serverResult != null) {
            FishingCommonWidgets.renderResultCard(canvas, this.width, this.height, serverResult);
            return;
        }
        int patternElapsedMs = controller.getTotalElapsedMs() - countdownMs;
        boolean inCountdown = (phase == Phase.PLAYING && patternElapsedMs < 0);
        OsuArenaRenderer.render(canvas, this.width, this.height, cursorX, cursorY,
                tier, startPayload, pattern, visualCfg, controller,
                countdownMs, inCountdown, phase == Phase.AWAITING_RESULT);
    }

    // ── Ввод (мышь + клавиатура) и рендеринг (Stonecutter: 26.1+ vs <26.1) ──

//? if >= 26.1 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.cursorX = event.x();
        this.cursorY = event.y();
        if (phase == Phase.PLAYING && (event.button() == 0 || event.button() == 1)) {
            controller.handleTriggerAt(event.x(), event.y(), this.width, this.height);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (phase == Phase.SHOWING_RESULT && (event.key() == InputConstants.KEY_SPACE || event.key() == InputConstants.KEY_RETURN)) {
            super.onClose();
            return true;
        }
        if (phase == Phase.PLAYING) {
            InputConstants.Key pressed = InputConstants.getKey(event);
            boolean pianoDF = FishingKeyMappings.resolveLaneForKey(event, 2) >= 0;
            if (isOsuKeyboardTrigger(pressed, event.key(), pianoDF)) {
                if (heldTriggerKeys.add(pressed)) {
                    controller.handleTriggerAt(cursorX, cursorY, this.width, this.height);
                }
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        InputConstants.Key released = InputConstants.getKey(event);
        if (heldTriggerKeys.remove(released)) {
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        renderFrame(FishingDrawCanvas.wrap(g, this.font), mouseX, mouseY);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }
//?} else {
  /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.cursorX = mouseX;
        this.cursorY = mouseY;
        if (phase == Phase.PLAYING && (button == 0 || button == 1)) {
            controller.handleTriggerAt(mouseX, mouseY, this.width, this.height);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (phase == Phase.SHOWING_RESULT && (keyCode == InputConstants.KEY_SPACE || keyCode == InputConstants.KEY_RETURN)) {
            super.onClose();
            return true;
        }
        if (phase == Phase.PLAYING) {
            InputConstants.Key pressed = InputConstants.getKey(keyCode, scanCode);
            boolean pianoDF = FishingKeyMappings.resolveLaneForKey(keyCode, scanCode, 2) >= 0;
            if (isOsuKeyboardTrigger(pressed, keyCode, pianoDF)) {
                if (heldTriggerKeys.add(pressed)) {
                    controller.handleTriggerAt(cursorX, cursorY, this.width, this.height);
                }
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        InputConstants.Key released = InputConstants.getKey(keyCode, scanCode);
        if (heldTriggerKeys.remove(released)) {
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderFrame(FishingDrawCanvas.wrap(g, this.font), mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }*/
//?}
}
