package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingSession;
import com.hs1n.lifeXp_challenge.network.FishingPayloads;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;*/
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class FishingScreen extends Screen {

    private enum Phase {
        PLAYING,
        AWAITING_RESULT,
        SHOWING_RESULT
    }

    private static final long RESULT_AUTO_CLOSE_MS = 3200L;

    private final FishingPayloads.StartPayload startPayload;
    private final FishingCatchTier tier;
    private final ReelController reel;

    private Phase phase = Phase.PLAYING;
    private boolean spaceDown = false;
    private boolean abortSent = false;
    private boolean serverAborted = false;

    private long waitingSinceMs = 0L;
    private long resultShownAtMs = 0L;
    private FishingPayloads.ResultPayload serverResult = null;
    private Button closeButton = null;

    public FishingScreen(FishingPayloads.StartPayload payload) {
        super(Component.translatable("lifexp.fishing.screen.title"));
        this.startPayload = payload;
        this.tier = FishingCatchTier.fromOrdinal(payload.tierOrdinal());
        this.reel = new ReelController(
                payload.seed(),
                payload.catchZone(),
                payload.fishSpeed(),
                payload.tensionRate(),
                payload.maxDurationMs()
        );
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
        ClientNetworkingHelper.clearActiveFishingScreen(this);
        sendAbortIfNeeded();
        super.removed();
    }

    private void sendAbortIfNeeded() {
        if (phase == Phase.PLAYING && !abortSent && !serverAborted) {
            abortSent = true;
            LifeXpNetworking.sendFishingAbort(startPayload.sessionId());
        }
    }

    public void handleServerAbort(long sessionId) {
        if (sessionId != startPayload.sessionId()) return;
        serverAborted = true;
        abortSent = true;
        super.onClose();
    }

    public void applyServerResult(FishingPayloads.ResultPayload result) {
        if (result == null || result.sessionId() != startPayload.sessionId()) return;
        this.serverResult = result;
        this.phase = Phase.SHOWING_RESULT;
        this.resultShownAtMs = System.currentTimeMillis();

        FishingSession.Outcome outcome = FishingSession.Outcome.fromOrdinal(result.outcomeOrdinal());
        playOutcomeSound(outcome);
        addCloseButton();
    }

    private void addCloseButton() {
        if (closeButton != null) return;
        int cardW = 228;
        int cardH = 142;
        int cardX = (this.width - cardW) / 2;
        int cardY = (this.height - cardH) / 2;
        closeButton = this.addRenderableWidget(
                Button.builder(Component.translatable("lifexp.fishing.result.close"), btn -> super.onClose())
                        .bounds(cardX + (cardW - 104) / 2, cardY + cardH - 26, 104, 20)
                        .build()
        );
    }

    @Override
    protected void init() {
        super.init();
        if (phase == Phase.SHOWING_RESULT) {
            closeButton = null;
            addCloseButton();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (phase == Phase.PLAYING) {
            stepSimulation();
        } else if (phase == Phase.AWAITING_RESULT) {
            if (System.currentTimeMillis() - waitingSinceMs > 6000L) {
                super.onClose();
            }
        } else if (phase == Phase.SHOWING_RESULT) {
            if (System.currentTimeMillis() - resultShownAtMs > RESULT_AUTO_CLOSE_MS) {
                super.onClose();
            }
        }
    }

    private void stepSimulation() {
        reel.update(spaceDown);
        if (reel.isFinished()) {
            phase = Phase.AWAITING_RESULT;
            waitingSinceMs = System.currentTimeMillis();
            LifeXpNetworking.sendFishingFinish(
                    startPayload.sessionId(),
                    reel.isCaught(),
                    reel.isPerfect(),
                    reel.elapsedMs(),
                    reel.strikesLanded,
                    reel.strikesMissed
            );
        }
    }

    private void renderFrame(FishingDrawCanvas canvas) {
        if (phase == Phase.PLAYING) {
            stepSimulation();
        }
        if (phase == Phase.SHOWING_RESULT && serverResult != null) {
            renderResultCard(canvas);
            return;
        }

        int panelW = 224;
        int panelH = 166;
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // Backing panel
        canvas.fill(px, py, px + panelW, py + panelH, 0xCC0D1622);
        canvas.outline(px, py, panelW, panelH, reel.surging ? 0xFFFFB74D : tier.color());

        // Top timer bar
        float timeRatio = reel.remainingMs() / (float) Math.max(1, startPayload.maxDurationMs());
        int timerW = (int) ((panelW - 16) * timeRatio);
        canvas.fill(px + 8, py + 22, px + panelW - 8, py + 25, 0xFF1F2B3A);
        canvas.fill(px + 8, py + 22, px + 8 + timerW, py + 25, timeRatio < 0.25f ? 0xFFFF5555 : tier.color());

        // Left: vertical depth & catch zone bar
        int barX = px + 24;
        int barY = py + 34;
        int barW = 22;
        int barH = 104;
        canvas.fill(barX, barY, barX + barW, barY + barH, 0xFF0A2438);
        canvas.outline(barX, barY, barW, barH, 0xFF3E6B89);

        int zoneH = Math.max(10, Math.round(barH * reel.catchZoneSize()));
        int zoneTop = barY + barH - Math.round((reel.zoneY + reel.catchZoneSize()) * barH);
        int zoneColor = reel.isFishInZone() ? 0xAA3AD96B : 0x883585A8;
        canvas.fill(barX + 2, zoneTop, barX + barW - 2, zoneTop + zoneH, zoneColor);
        canvas.outline(barX + 2, zoneTop, barW - 4, zoneH, reel.isFishInZone() ? 0xFF9BFFB8 : 0xFF7EC8E3);

        // Fish marker inside depth bar
        int fishCenterY = barY + barH - Math.round(reel.fishY * barH);
        int fishColor = reel.surging ? 0xFFFF9800 : tier.color();
        canvas.fill(barX + 4, fishCenterY - 4, barX + barW - 4, fishCenterY + 4, fishColor);
        canvas.fill(barX + barW - 7, fishCenterY - 2, barX + barW - 5, fishCenterY, 0xFF0D1622);

        // Tension bar next to depth bar
        int tensX = barX + barW + 10;
        int tensW = 10;
        canvas.fill(tensX, barY, tensX + tensW, barY + barH, 0xFF171E29);
        canvas.outline(tensX, barY, tensW, barH, 0xFF47576B);
        int tensFill = Math.round(barH * reel.tension);
        int tensColor = reel.tension > 0.78f ? 0xFFFF4444 : (reel.tension > 0.50f ? 0xFFFFB74D : 0xFF4ADE80);
        canvas.fill(tensX + 1, barY + barH - tensFill, tensX + tensW - 1, barY + barH - 1, tensColor);

        // Right: circular reel
        int reelCx = px + 148;
        int reelCy = py + 86;
        int reelR = 40;
        canvas.fillCircle(reelCx, reelCy, reelR, 0xFF132030);
        canvas.drawRing(reelCx, reelCy, reelR, 4, reel.surging ? 0xFF7A4E1D : 0xFF2B4159);

        // Catch progress arc along the outer rim
        if (reel.reelProgress > 0.01f) {
            float progSpan = (float) (Math.PI * 2.0 * reel.reelProgress);
            canvas.drawArc(reelCx, reelCy, reelR - 1, 3, (float) (-Math.PI / 2.0), progSpan, 0xFF4ADE80);
        }

        // Golden sweet-spot strike arc during fish surge
        if (reel.surging) {
            canvas.drawArc(reelCx, reelCy, reelR - 7, 5, reel.strikeArcStart, reel.strikeArcSpan, 0xFFFFD700);
        }

        // Rotating reel needle
        int tipX = reelCx + (int) Math.round(Math.cos(reel.reelAngle) * (reelR - 6));
        int tipY = reelCy + (int) Math.round(Math.sin(reel.reelAngle) * (reelR - 6));
        canvas.drawLine(reelCx, reelCy, tipX, tipY, 3, reel.surging ? 0xFFFFFFFF : 0xFF8BE9FD);
        canvas.fillCircle(reelCx, reelCy, 5, 0xFFE2E8F0);

        canvas.nextTextLayer();

        canvas.centeredText(Component.translatable(tier.translationKey()), px + panelW / 2, py + 8, tier.color());

        int pct = Math.min(100, Math.round(reel.reelProgress * 100f));
        canvas.centeredText(pct + "%", reelCx, reelCy + 12, 0xFFE2E8F0);

        if (phase == Phase.AWAITING_RESULT) {
            canvas.centeredText(Component.translatable("lifexp.fishing.awaiting_result"), px + panelW / 2, py + panelH - 18, 0xFFAAAAAA);
        } else if (reel.elapsedMs() < reel.feedbackUntilMs && !reel.feedbackKey.isEmpty()) {
            canvas.centeredText(Component.translatable(reel.feedbackKey), px + panelW / 2, py + panelH - 18, reel.feedbackColor);
        } else {
            String hintKey = reel.surging ? "lifexp.fishing.hint.strike" : "lifexp.fishing.hint.reel";
            int hintColor = reel.surging ? 0xFFFFD700 : 0xFFCBD5E1;
            canvas.centeredText(Component.translatable(hintKey), px + panelW / 2, py + panelH - 18, hintColor);
        }

        canvas.centeredText(Component.translatable("lifexp.fishing.hud.esc_hint"), px + panelW / 2, py + panelH + 6, 0xAA94A3B8);
    }

    private void renderResultCard(FishingDrawCanvas canvas) {
        int cardW = 228;
        int cardH = 142;
        int x = (this.width - cardW) / 2;
        int y = (this.height - cardH) / 2;

        FishingSession.Outcome outcome = FishingSession.Outcome.fromOrdinal(serverResult.outcomeOrdinal());
        int accent = switch (outcome) {
            case PERFECT -> 0xFFFFD700;
            case SUCCESS -> 0xFF4ADE80;
            case FAIL -> 0xFFFF5555;
        };

        canvas.fill(x, y, x + cardW, y + cardH, 0xE60D1622);
        canvas.outline(x, y, cardW, cardH, accent);
        canvas.nextTextLayer();

        String titleKey = switch (outcome) {
            case PERFECT -> "lifexp.fishing.result.perfect";
            case SUCCESS -> "lifexp.fishing.result.success";
            case FAIL -> "lifexp.fishing.result.fail";
        };
        canvas.centeredText(Component.translatable(titleKey), x + cardW / 2, y + 12, accent);

        int lineY = y + 34;
        if (outcome != FishingSession.Outcome.FAIL) {
            String catchKey = serverResult.bonusDrop()
                    ? "lifexp.fishing.result.caught_upgraded"
                    : "lifexp.fishing.result.caught";
            canvas.wordWrap(Component.translatable(catchKey, serverResult.caughtSummary()), x + 14, lineY, cardW - 28, 0xFFE2E8F0);
            lineY += 28;
        } else {
            canvas.centeredText(Component.translatable("lifexp.fishing.result.escaped"), x + cardW / 2, lineY, 0xFFCBD5E1);
            lineY += 22;
        }

        if (serverResult.strikesLanded() > 0) {
            canvas.centeredText(Component.translatable("lifexp.fishing.result.strikes", serverResult.strikesLanded()),
                    x + cardW / 2, lineY, 0xFF93C5FD);
            lineY += 14;
        }

        if (serverResult.xpGained() > 0) {
            canvas.centeredText(Component.translatable("lifexp.fishing.hud.xp_gain", serverResult.xpGained()),
                    x + cardW / 2, lineY, 0xFF4ADE80);
        } else if (serverResult.xpLost() > 0) {
            canvas.centeredText(Component.translatable("lifexp.fishing.hud.xp_loss", serverResult.xpLost()),
                    x + cardW / 2, lineY, 0xFFFF6666);
        }
    }

    private static void playOutcomeSound(FishingSession.Outcome outcome) {
        var sm = Minecraft.getInstance().getSoundManager();
        switch (outcome) {
            case PERFECT -> sm.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.3f, 0.7f));
            case SUCCESS -> sm.play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.15f, 0.7f));
            case FAIL -> sm.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.65f, 0.7f));
        }
    }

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
        if (phase == Phase.PLAYING && event.key() == InputConstants.KEY_SPACE) {
            if (!spaceDown) {
                spaceDown = true;
                reel.onSpaceTap();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (event.key() == InputConstants.KEY_SPACE) {
            spaceDown = false;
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
        if (phase == Phase.PLAYING && keyCode == InputConstants.KEY_SPACE) {
            if (!spaceDown) {
                spaceDown = true;
                reel.onSpaceTap();
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_SPACE) {
            spaceDown = false;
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
