package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.client.fishing.duel.DuelEdgeBandRenderer;
import com.hs1n.lifeXp_challenge.client.fishing.duel.DuelEffectsRenderer;
import com.hs1n.lifeXp_challenge.client.fishing.duel.DuelHudRenderer;
import com.hs1n.lifeXp_challenge.client.fishing.duel.DuelPalette;
import com.hs1n.lifeXp_challenge.client.fishing.duel.DuelSessionController;
import com.hs1n.lifeXp_challenge.client.fishing.duel.DuelVisualConfigSnapshot;
import com.hs1n.lifeXp_challenge.client.fishing.duel.DuelVisualSchedule;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.fishing.DuelPatternGenerator;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import com.mojang.blaze3d.platform.InputConstants;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;*/
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Экран-фасад режима «Дуэль-танец» (DUEL) с периферийной подсветкой краёв экрана.
 * Управляет жизненным циклом Screen и вводом с клавиатуры; игровая логика, расписание,
 * отрисовка полос, эффекты и HUD вынесены в пакет {@code client.fishing.duel}.
 */
public class DuelFishingScreen extends Screen implements ActiveFishingScreen {

    private enum Phase {
        PLAYING,
        AWAITING_RESULT,
        SHOWING_RESULT
    }

    /** Совместимость со вспомогательными проверками расписания. */
    static record VisualSchedule(int[] approachStartMs, int[] streakRemaining, boolean[] partOfStreak) {
    }

    private final FishingMinigamePayloads.StartFishingMinigamePayload startPayload;
    private final DuelPatternGenerator.GeneratedDuelPattern pattern;
    private final FishingCatchTier tier;
    private final int countdownMs;

    private final DuelVisualConfigSnapshot visualCfg;
    private final DuelVisualSchedule.Schedule schedule;
    private final DuelEffectsRenderer effects = new DuelEffectsRenderer();
    private final DuelSessionController controller;
    private final boolean[] dirKeyDown = new boolean[DuelPalette.DIR_COUNT];

    private Phase phase = Phase.PLAYING;
    private boolean abortSent = false;
    private boolean serverAborted = false;

    private long waitingResultSinceMs = 0L;
    private long resultShownAtMs = 0L;
    private FishingMinigamePayloads.FishingMinigameResultPayload serverResult = null;
    private Button closeResultButton = null;

    public DuelFishingScreen(FishingMinigamePayloads.StartFishingMinigamePayload payload) {
        super(Component.translatable("lifexp.fishing.mode.duel"));
        this.startPayload = payload;
        this.pattern = DuelPatternGenerator.generate(payload.seed(), payload.patternParams(), payload.modeExtraParam());
        this.tier = FishingCatchTier.fromOrdinal(payload.tierOrdinal());
        this.countdownMs = Math.max(0, payload.countdownMs());

        this.visualCfg = DuelVisualConfigSnapshot.capture(LifeXpConfig.INSTANCE.getFishing());
        this.schedule = DuelVisualSchedule.compute(pattern.events(), visualCfg.approachMs(), visualCfg.minGapMs());
        this.controller = new DuelSessionController(payload, pattern, countdownMs, visualCfg, schedule, effects);
    }

    static VisualSchedule computeVisualSchedule(List<DuelPatternGenerator.DuelEvent> events, int approachMs, int minGapMs) {
        DuelVisualSchedule.Schedule s = DuelVisualSchedule.compute(events, approachMs, minGapMs);
        return new VisualSchedule(s.approachStartMs(), s.streakRemaining(), s.partOfStreak());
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
        if (controller.updatePlayback()) {
            int patternElapsedMs = controller.getTotalElapsedMs() - countdownMs;
            phase = Phase.AWAITING_RESULT;
            waitingResultSinceMs = System.currentTimeMillis();
            LifeXpNetworking.sendFishingFinish(startPayload.sessionId(), patternElapsedMs, controller.getRecordedInputs());
        }
    }

    private void renderFrame(FishingDrawCanvas canvas) {
        if (phase == Phase.PLAYING) {
            stepPlayback();
        }
        if (phase == Phase.SHOWING_RESULT && serverResult != null) {
            DuelHudRenderer.renderDuelResultCard(canvas, this.width, this.height, visualCfg.edgeBandWidthPct(), serverResult);
            return;
        }

        int totalElapsedMs = controller.getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        int visualTimeMs = patternElapsedMs + visualCfg.visualOffsetMs();
        boolean inCountdown = (phase == Phase.PLAYING && patternElapsedMs < 0);

        int bandW = DuelPalette.clampInt((int) Math.round(this.width * visualCfg.edgeBandWidthPct() / 100.0), 26, Math.max(26, this.width / 3));
        int bandH = DuelPalette.clampInt((int) Math.round(this.height * visualCfg.edgeBandWidthPct() / 100.0), 24, Math.max(24, this.height / 3));
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        DuelVisualSchedule.ActiveBandsState bands = DuelVisualSchedule.computeActiveBands(
                pattern.events(), schedule, controller.getEventResolved(), controller.getEventBaited(),
                totalElapsedMs, visualTimeMs, inCountdown,
                startPayload.goodWindowMs(), startPayload.perfectWindowMs());

        int[] bcx = new int[DuelPalette.DIR_COUNT];
        int[] bcy = new int[DuelPalette.DIR_COUNT];
        for (int dir = 0; dir < DuelPalette.DIR_COUNT; dir++) {
            DuelEdgeBandRenderer.renderEdgeBandBase(canvas, this.width, this.height, dir, bandW, bandH,
                    visualCfg.colorblindMode(), totalElapsedMs, inCountdown,
                    bands.intensity[dir], bands.isFeint[dir], bands.sweepU[dir],
                    bands.inHitWindow[dir], bands.inPerfectWindow[dir]);

            if (!inCountdown) {
                effects.renderFeedbackOverlay(canvas, this.width, this.height, dir, bandW, bandH,
                        visualCfg.colorblindMode(), bands.isFeint[dir], visualTimeMs);

                if (!bands.isFeint[dir] && bands.showStreak[dir] && bands.streakRem[dir] > 0) {
                    DuelHudRenderer.computeBadgePosition(this.width, this.height, dir, bandW, bandH, bcx, bcy);
                    DuelHudRenderer.drawStreakPips(canvas, dir, bcx[dir], bcy[dir], bands.streakRem[dir],
                            DuelPalette.dirHighlightColor(dir, visualCfg.colorblindMode()));
                }
            }
        }

        if (!inCountdown) {
            effects.renderAllPerfectSparks(canvas, this.width, this.height, bandW, bandH, visualCfg.colorblindMode(), visualTimeMs);
        }

        if (visualCfg.showCenterFish()) {
            double bpm = startPayload.patternParams().bpm();
            double beatPhase = (Math.max(0, totalElapsedMs) / (60000.0 / Math.max(40.0, bpm))) * Math.PI * 2.0;
            int swayX = (int) Math.round(Math.sin(beatPhase * 0.5) * 3.0);
            int swayY = (int) Math.round(Math.sin(beatPhase) * 2.0);
            if (totalElapsedMs < controller.getLastLungeUntilTotalMs() && controller.getLastLungeDir() >= 0) {
                swayX += DuelPalette.DIR_DX[controller.getLastLungeDir()] * 5;
                swayY += DuelPalette.DIR_DY[controller.getLastLungeDir()] * 5;
            }
            DuelEffectsRenderer.drawFishSilhouette(canvas, centerX + swayX, centerY + swayY,
                    Math.sin(beatPhase) > 0.72, tier.getAccentColor());
        }

        if (visualCfg.legacyRings()) {
            DuelEffectsRenderer.renderLegacyRingsGeometry(canvas, centerX, centerY, visualCfg.colorblindMode(),
                    totalElapsedMs, visualTimeMs, inCountdown, startPayload.goodWindowMs(),
                    pattern.events(), controller.getEventResolved(), schedule.approachStartMs());
        }

        DuelHudRenderer.HudSnapshot hud = controller.buildHudSnapshot(
                totalElapsedMs, patternElapsedMs, visualTimeMs, inCountdown, phase == Phase.AWAITING_RESULT);
        DuelHudRenderer.renderHudCountdownAndText(canvas, this.font, this.width, this.height, bandW, bandH,
                tier, startPayload, visualCfg, bands, effects, hud);
    }

    // ── Ввод с клавиатуры и точки входа рендера (Stonecutter: 26.1+ vs <26.1) ──

//? if >= 26.1 {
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
            int dir = FishingKeyMappings.resolveDuelDirectionForKey(event);
            if (dir >= 0) {
                if (!dirKeyDown[dir]) {
                    dirKeyDown[dir] = true;
                    controller.handleDirectionPress(dir);
                }
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        int dir = FishingKeyMappings.resolveDuelDirectionForKey(event);
        if (dir >= 0 && dir < dirKeyDown.length) {
            dirKeyDown[dir] = false;
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        renderFrame(FishingDrawCanvas.wrap(g, this.font));
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }
//?} else {
  /*@Override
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
            int dir = FishingKeyMappings.resolveDuelDirectionForKey(keyCode, scanCode);
            if (dir >= 0) {
                if (!dirKeyDown[dir]) {
                    dirKeyDown[dir] = true;
                    controller.handleDirectionPress(dir);
                }
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        int dir = FishingKeyMappings.resolveDuelDirectionForKey(keyCode, scanCode);
        if (dir >= 0 && dir < dirKeyDown.length) {
            dirKeyDown[dir] = false;
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderFrame(FishingDrawCanvas.wrap(g, this.font));
        super.render(g, mouseX, mouseY, partialTick);
    }*/
//?}
}
