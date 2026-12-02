package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.client.fishing.piano.PianoBoardRenderer;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.fishing.FishingPatternGenerator;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Экран ритм-мини-игры рыбалки (режим «Пианино»).
 * Управляет жизненным циклом Screen, воспроизведением паттерна и вводом дорожек;
 * отрисовка доски вынесена в {@link PianoBoardRenderer}, итоговая карточка — в {@link FishingCommonWidgets}.
 */
public class FishingMinigameScreen extends Screen implements ActiveFishingScreen {

    private enum Phase {
        PLAYING,
        AWAITING_RESULT,
        SHOWING_RESULT
    }

    /** Автозакрытие итоговой карточки (мс), можно закрыть раньше по Space/Enter/кнопке. */
    public static final long RESULT_AUTO_CLOSE_MS = 3500L;

    private final FishingMinigamePayloads.StartFishingMinigamePayload startPayload;
    private final FishingPatternGenerator.GeneratedPattern pattern;
    private final FishingCatchTier tier;
    private final int laneCount;
    private final int countdownMs;

    private final List<FishingMinigameValidator.NoteHitInput> recordedInputs = new ArrayList<>();
    private final boolean[] noteResolved;
    private final long[] laneFlashUntilMs;
    private final boolean[] laneKeyDown;

    private final long startNanoTime;
    private Phase phase = Phase.PLAYING;
    private boolean abortSent = false;
    private boolean serverAborted = false;

    private int lastAnnouncedCountdownSec = -1;
    private boolean goCued = false;
    private long goBannerUntilMs = 0L;

    private int nextBeatIndex = 0;
    private boolean tempoShiftCued = false;
    private int previewCombo = 0;
    private int previewMaxCombo = 0;
    private int previewPerfects = 0;
    private int previewGoods = 0;
    private int previewMisses = 0;
    private int previewStrayMisses = 0;

    private String lastJudgeKey = "";
    private int lastJudgeColor = 0xFFFFFFFF;
    private long lastJudgeUntilMs = 0L;
    private long tempoBannerUntilMs = 0L;

    private long waitingResultSinceMs = 0L;
    private long resultShownAtMs = 0L;
    private FishingMinigamePayloads.FishingMinigameResultPayload serverResult = null;
    private Button closeResultButton = null;

    public FishingMinigameScreen(FishingMinigamePayloads.StartFishingMinigamePayload payload) {
        super(Component.translatable("lifexp.fishing.screen.title"));
        this.startPayload = payload;
        this.pattern = FishingPatternGenerator.generate(payload.seed(), payload.patternParams());
        this.tier = FishingCatchTier.fromOrdinal(payload.tierOrdinal());
        this.laneCount = Math.max(2, Math.min(6, payload.patternParams().laneCount()));
        this.countdownMs = Math.max(0, payload.countdownMs());
        this.noteResolved = new boolean[pattern.notes().size()];
        this.laneFlashUntilMs = new long[laneCount];
        this.laneKeyDown = new boolean[laneCount];
        this.startNanoTime = System.nanoTime();
        if (this.countdownMs <= 0) {
            this.goCued = true;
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

    private int getTotalElapsedMs() {
        return (int) ((System.nanoTime() - startNanoTime) / 1_000_000L);
    }

    private int getPatternElapsedMs() {
        return getTotalElapsedMs() - countdownMs;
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
            updatePlayback();
        } else if (phase == Phase.AWAITING_RESULT) {
            if (System.currentTimeMillis() - waitingResultSinceMs > 6000L) {
                super.onClose();
            }
        } else if (phase == Phase.SHOWING_RESULT) {
            if (System.currentTimeMillis() - resultShownAtMs > RESULT_AUTO_CLOSE_MS) {
                super.onClose();
            }
        }
    }

    private void updatePlayback() {
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;

        if (patternElapsedMs < 0) {
            int secLeft = (int) Math.ceil((countdownMs - totalElapsedMs) / 1000.0);
            if (secLeft > 0 && secLeft != lastAnnouncedCountdownSec) {
                lastAnnouncedCountdownSec = secLeft;
                FishingSoundPlayer.playCountdownTick(false);
            }
            return;
        }

        if (!goCued) {
            goCued = true;
            goBannerUntilMs = System.currentTimeMillis() + 550L;
            FishingSoundPlayer.playCountdownTick(true);
        }

        List<FishingPatternGenerator.BeatMarker> beats = pattern.beats();
        while (nextBeatIndex < beats.size() && beats.get(nextBeatIndex).timeMs() <= patternElapsedMs) {
            FishingPatternGenerator.BeatMarker beat = beats.get(nextBeatIndex);
            FishingSoundPlayer.playMetronome(beat.downbeat());
            nextBeatIndex++;
        }

        if (!tempoShiftCued && pattern.tempoShiftTimeMs() > 0 && patternElapsedMs >= pattern.tempoShiftTimeMs()) {
            tempoShiftCued = true;
            tempoBannerUntilMs = System.currentTimeMillis() + 1800L;
            FishingSoundPlayer.playTempoShiftCue();
        }

        List<FishingPatternGenerator.RhythmNote> notes = pattern.notes();
        double goodWin = startPayload.goodWindowMs();
        for (int i = 0; i < notes.size(); i++) {
            if (noteResolved[i]) continue;
            FishingPatternGenerator.RhythmNote note = notes.get(i);
            if (patternElapsedMs - note.timeMs() > goodWin) {
                noteResolved[i] = true;
                previewMisses++;
                previewCombo = 0;
                showJudge("lifexp.fishing.judge.miss", 0xFFFF5555);
                FishingSoundPlayer.playMiss();
            } else if (note.timeMs() > patternElapsedMs + goodWin) {
                break;
            }
        }

        if (patternElapsedMs >= pattern.totalDurationMs()) {
            phase = Phase.AWAITING_RESULT;
            waitingResultSinceMs = System.currentTimeMillis();
            LifeXpNetworking.sendFishingFinish(startPayload.sessionId(), patternElapsedMs, recordedInputs);
        }
    }

    private void handleLanePress(int lane) {
        if (phase != Phase.PLAYING || lane < 0 || lane >= laneCount) return;

        int patternElapsedMs = getPatternElapsedMs();
        if (patternElapsedMs < 0) return;

        recordedInputs.add(new FishingMinigameValidator.NoteHitInput(lane, patternElapsedMs));
        laneFlashUntilMs[lane] = System.currentTimeMillis() + 130L;

        double perfectWin = startPayload.perfectWindowMs();
        double goodWin = startPayload.goodWindowMs();

        List<FishingPatternGenerator.RhythmNote> notes = pattern.notes();
        int bestIdx = -1;
        double bestDelta = Double.MAX_VALUE;

        for (int i = 0; i < notes.size(); i++) {
            if (noteResolved[i]) continue;
            FishingPatternGenerator.RhythmNote note = notes.get(i);
            if (note.lane() != lane) continue;

            double delta = Math.abs(patternElapsedMs - note.timeMs());
            if (delta <= goodWin && delta < bestDelta) {
                bestDelta = delta;
                bestIdx = i;
            }
            if (note.timeMs() - patternElapsedMs > goodWin) {
                break;
            }
        }

        if (bestIdx >= 0) {
            noteResolved[bestIdx] = true;
            FishingPatternGenerator.RhythmNote hitNote = notes.get(bestIdx);
            boolean isPerfect = bestDelta <= perfectWin;
            if (isPerfect) {
                previewPerfects++;
                showJudge("lifexp.fishing.judge.perfect", 0xFFFFD700);
            } else {
                previewGoods++;
                showJudge("lifexp.fishing.judge.good", 0xFF55E2E9);
            }
            previewCombo++;
            if (previewCombo > previewMaxCombo) {
                previewMaxCombo = previewCombo;
            }
            FishingSoundPlayer.playNoteHit(startPayload.timbreName(), hitNote.pitchStep(), isPerfect);
        } else {
            previewStrayMisses++;
            previewCombo = 0;
            showJudge("lifexp.fishing.judge.miss", 0xFFFF5555);
            FishingSoundPlayer.playMiss();
        }
    }

    private void showJudge(String translationKey, int color) {
        this.lastJudgeKey = translationKey;
        this.lastJudgeColor = color;
        this.lastJudgeUntilMs = System.currentTimeMillis() + 550L;
    }

    private void renderFrame(FishingDrawCanvas canvas) {
        if (phase == Phase.PLAYING) {
            updatePlayback();
        }
        if (phase == Phase.SHOWING_RESULT && serverResult != null) {
            FishingCommonWidgets.renderResultCard(canvas, this.width, this.height, serverResult);
            return;
        }
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        PianoBoardRenderer.RenderState st = new PianoBoardRenderer.RenderState(
                totalElapsedMs, patternElapsedMs, countdownMs,
                phase == Phase.PLAYING && patternElapsedMs < 0,
                phase == Phase.AWAITING_RESULT,
                System.currentTimeMillis(), laneCount, noteResolved, laneFlashUntilMs,
                goBannerUntilMs, tempoBannerUntilMs, lastJudgeKey, lastJudgeColor, lastJudgeUntilMs,
                previewCombo, previewMaxCombo, previewPerfects, previewGoods, previewMisses + previewStrayMisses
        );
        PianoBoardRenderer.renderPlayBoard(canvas, this.width, this.height, tier, startPayload, pattern, st);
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
            int lane = FishingKeyMappings.resolveLaneForKey(event, laneCount);
            if (lane >= 0) {
                if (!laneKeyDown[lane]) {
                    laneKeyDown[lane] = true;
                    handleLanePress(lane);
                }
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        int lane = FishingKeyMappings.resolveLaneForKey(event, laneCount);
        if (lane >= 0 && lane < laneKeyDown.length) {
            laneKeyDown[lane] = false;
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
            int lane = FishingKeyMappings.resolveLaneForKey(keyCode, scanCode, laneCount);
            if (lane >= 0) {
                if (!laneKeyDown[lane]) {
                    laneKeyDown[lane] = true;
                    handleLanePress(lane);
                }
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        int lane = FishingKeyMappings.resolveLaneForKey(keyCode, scanCode, laneCount);
        if (lane >= 0 && lane < laneKeyDown.length) {
            laneKeyDown[lane] = false;
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Не затемняем весь мир, чтобы игрок видел окружение и мобов
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderFrame(FishingDrawCanvas.wrap(g, this.font));
        super.render(g, mouseX, mouseY, partialTick);
    }*/
//?}
}
