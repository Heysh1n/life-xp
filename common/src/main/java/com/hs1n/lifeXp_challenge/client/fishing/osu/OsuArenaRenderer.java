package com.hs1n.lifeXp_challenge.client.fishing.osu;

import com.hs1n.lifeXp_challenge.client.fishing.FishingCommonWidgets;
import com.hs1n.lifeXp_challenge.client.fishing.FishingDrawCanvas;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.OsuPatternGenerator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Версионно-независимый рендерер режима «osu! Circles» через {@link FishingDrawCanvas}:
 * направляющие точки (follow points), круги с номерами комбо и белой окантовкой,
 * сужающиеся approach-кольца, всплывающие индикаторы попадания и компактный HUD.
 */
public final class OsuArenaRenderer {

    private record VisibleCircle(
            OsuPatternGenerator.OsuCircle circle,
            int cx,
            int cy,
            float alpha,
            float approachScale,
            boolean hovered
    ) {}

    private OsuArenaRenderer() {}

    public static void render(
            FishingDrawCanvas g,
            int screenW,
            int screenH,
            double cursorX,
            double cursorY,
            FishingCatchTier tier,
            FishingMinigamePayloads.StartFishingMinigamePayload startPayload,
            OsuPatternGenerator.GeneratedOsuPattern pattern,
            OsuVisualConfigSnapshot cfg,
            OsuSessionController controller,
            int countdownMs,
            boolean inCountdown,
            boolean awaitingResult
    ) {
        int totalElapsedMs = controller.getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        int centerX = screenW / 2;
        int centerY = screenH / 2;
        int radius = cfg.circleRadiusPx();
        int approachMs = cfg.approachMs();
        double goodWin = startPayload.goodWindowMs();

        // 1. Собираем видимые неразрешённые круги
        List<VisibleCircle> visible = new ArrayList<>();
        if (!inCountdown) {
            List<OsuPatternGenerator.OsuCircle> circles = pattern.circles();
            boolean[] resolved = controller.getCircleResolved();
            double radiusSq = (double) radius * radius;
            for (int i = 0; i < circles.size(); i++) {
                if (resolved[i]) continue;
                OsuPatternGenerator.OsuCircle c = circles.get(i);
                int timeUntil = c.hitTimeMs() - patternElapsedMs;
                if (timeUntil > approachMs) break;
                if (timeUntil < -(int) Math.ceil(goodWin)) continue;

                int cx = OsuSessionController.toScreenX(c.normX(), screenW, radius);
                int cy = OsuSessionController.toScreenY(c.normY(), screenH, radius);
                float u = OsuPalette.clamp01(1.0f - (float) timeUntil / Math.max(1.0f, (float) approachMs));
                float alpha = (timeUntil >= 0)
                        ? OsuPalette.clamp01(u / 0.22f)
                        : OsuPalette.clamp01(1.0f - (float) (-timeUntil) / Math.max(1.0f, (float) goodWin));
                float approachScale = (timeUntil >= 0)
                        ? (1.0f + 1.55f * (1.0f - u))
                        : 1.0f;

                double dx = cursorX - cx;
                double dy = cursorY - cy;
                boolean hovered = (dx * dx + dy * dy) <= radiusSq;
                visible.add(new VisibleCircle(c, cx, cy, alpha, approachScale, hovered));
            }
        }

        // 2. Направляющие точки (follow points) между соседними кругами одной комбо-группы
        if (!inCountdown) {
            renderFollowPoints(g, screenW, screenH, radius, approachMs, patternElapsedMs, pattern.circles(), controller.getCircleResolved());
        }

        // 3. Расходящиеся кольца-вспышки при PERFECT/GOOD
        for (OsuSessionController.RingBurst burst : controller.getBursts()) {
            int age = totalElapsedMs - burst.createdTotalMs();
            if (age < 0 || age > OsuPalette.BURST_DURATION_MS) continue;
            float p = (float) age / OsuPalette.BURST_DURATION_MS;
            int r = radius + Math.round(p * 16.0f);
            float a = (1.0f - p) * (1.0f - p) * 0.85f;
            g.drawCircleOutline(burst.x(), burst.y(), r, 2, OsuPalette.withAlpha(burst.color(), a));
        }

        // 4. Рисуем Hit Circles в обратном порядке (более ранний круг всегда поверх более позднего)
        for (int i = visible.size() - 1; i >= 0; i--) {
            VisibleCircle vc = visible.get(i);
            drawHitCircleGeometry(g, vc, radius);
        }

        // 5. Компактный верхний HUD (геометрия)
        int hudW = Math.min(276, Math.max(160, screenW - 24));
        int hudH = 34;
        int hudX = centerX - hudW / 2;
        int hudY = 6;
        g.fill(hudX, hudY, hudX + hudW, hudY + hudH, 0xA80B0E16);
        g.outline(hudX, hudY, hudW, hudH, (tier.getAccentColor() & 0x00FFFFFF) | 0xCC000000);

        float progress = inCountdown
                ? 0.0f
                : OsuPalette.clamp01((float) patternElapsedMs / Math.max(1, pattern.totalDurationMs()));
        int barX1 = hudX + 4;
        int barX2 = hudX + hudW - 4;
        int barY = hudY + 14;
        int fillW = Math.round((barX2 - barX1) * progress);
        g.fill(barX1, barY, barX2, barY + 3, 0xAA1F2433);
        if (fillW > 0) {
            g.fill(barX1, barY, barX1 + fillW, barY + 3, tier.getAccentColor());
        }

        // 6. Карточка обратного отсчёта в центре
        if (inCountdown) {
            int secLeft = Math.max(1, (int) Math.ceil((countdownMs - totalElapsedMs) / 1000.0));
            int boxW = 80;
            int boxH = 68;
            int boxX = centerX - boxW / 2;
            int boxY = centerY - boxH / 2;
            g.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xD80D1018);
            g.outline(boxX, boxY, boxW, boxH, tier.getAccentColor());
            FishingCommonWidgets.drawBigNumber(g, secLeft, centerX, boxY + 10, tier.getAccentColor());
        }

        // ── Переход на текстовый слой (обязательно для 26.1+ GuiGraphicsExtractor!) ──
        g.nextTextLayer();

        // Цифры comboNumber по центру каждого круга (тоже в обратном порядке)
        for (int i = visible.size() - 1; i >= 0; i--) {
            VisibleCircle vc = visible.get(i);
            int txtColor = OsuPalette.withAlpha(0xFFFFFFFF, Math.max(0.25f, vc.alpha()));
            g.centeredText(String.valueOf(vc.circle().comboNumber()), vc.cx(), vc.cy() - 4, txtColor);
        }

        // Всплывающие индикаторы попадания (PERFECT / GOOD / MISS) на месте круга
        for (OsuSessionController.HitPopup popup : controller.getPopups()) {
            int age = totalElapsedMs - popup.createdTotalMs();
            if (age < 0 || age > OsuPalette.POPUP_DURATION_MS) continue;
            float p = (float) age / OsuPalette.POPUP_DURATION_MS;
            int riseY = popup.y() - 6 - Math.round(p * 14.0f);
            float alpha = (p < 0.65f) ? 1.0f : (1.0f - (p - 0.65f) / 0.35f);
            int col = OsuPalette.withAlpha(popup.color(), alpha);
            g.centeredText(Component.translatable(popup.judgeKey()).withStyle(ChatFormatting.BOLD),
                    popup.x(), riseY, col);
        }

        // Текст верхнего HUD
        Component header = Component.translatable("lifexp.fishing.mode.osu_circles")
                .append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable(tier.getTranslationKey()).withStyle(ChatFormatting.BOLD));
        g.centeredText(header, centerX, hudY + 3, tier.getAccentColor());

        double liveMult = Math.min(startPayload.maxRewardMultiplier(),
                1.0 + controller.getPreviewMaxCombo() * startPayload.comboMultiplierStep());
        int estLoss = controller.getTotalMisses() * startPayload.xpLossPerMiss();
        int estGain = (int) Math.round(startPayload.baseCatchXp() * liveMult);
        int accPct = (int) Math.round(controller.getLiveAccuracyPct());

        String statsLine = "x" + controller.getPreviewCombo()
                + "  " + accPct + "%"
                + "  " + (controller.getPreviewPerfects() + controller.getPreviewGoods()) + "/" + pattern.circles().size()
                + "  +" + estGain + "XP"
                + (estLoss > 0 ? "  -" + estLoss : "");
        int statsColor = (estLoss > 0 && estLoss > estGain) ? 0xFFFF8080 : 0xFFE6ECF8;
        g.centeredText(statsLine, centerX, hudY + 21, statsColor);

        // Нижняя подсказка управления
        Component hint = Component.translatable("lifexp.fishing.osu.controls_hint")
                .withStyle(ChatFormatting.AQUA)
                .append(Component.literal("  ·  ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable("lifexp.fishing.hud.esc_hint").withStyle(ChatFormatting.GRAY));
        g.centeredText(hint, centerX, screenH - 12, 0xFFCFD6E6);

        // Отсчёт / GO! / смена темпа / ожидание
        if (inCountdown) {
            g.centeredText(Component.translatable("lifexp.fishing.countdown.ready").withStyle(ChatFormatting.GRAY),
                    centerX, centerY + 22, 0xFFCFD6E6);
        } else if (totalElapsedMs < controller.getGoBannerUntilTotalMs()) {
            g.centeredText(Component.translatable("lifexp.fishing.countdown.go").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    centerX, centerY - 24, 0xFF4ADE4A);
        }

        if (!inCountdown && totalElapsedMs < controller.getTempoBannerUntilTotalMs()) {
            g.centeredText(Component.translatable("lifexp.fishing.tempo_shift").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    centerX, hudY + hudH + 5, 0xFFFFD700);
        }

        if (awaitingResult) {
            g.centeredText(Component.translatable("lifexp.fishing.awaiting_result").withStyle(ChatFormatting.AQUA),
                    centerX, centerY - 4, 0xFF55E2E9);
        }
    }

    private static void drawHitCircleGeometry(FishingDrawCanvas g, VisibleCircle vc, int radius) {
        int cx = vc.cx();
        int cy = vc.cy();
        float alpha = vc.alpha();
        int mainColor = OsuPalette.comboMain(vc.circle().comboGroup());
        int innerColor = OsuPalette.comboInner(vc.circle().comboGroup());

        // Мягкая тёмная подложка-тень для контраста на ярком фоне мира
        g.fillCircle(cx, cy, radius + 2, OsuPalette.withAlpha(0xFF0A0D14, alpha * 0.55f));

        // Заливка цветом комбо-группы + более глубокий центр для читаемости цифры
        g.fillCircle(cx, cy, radius, OsuPalette.withAlpha(mainColor, alpha * 0.88f));
        g.fillCircle(cx, cy, Math.max(4, radius - 5), OsuPalette.withAlpha(innerColor, alpha * 0.65f));

        // Белая окантовка (при наведении курсора становится ярче и чуть толще)
        int borderThickness = vc.hovered() ? 3 : 2;
        int borderColor = vc.hovered()
                ? OsuPalette.withAlpha(0xFFFFFFFF, Math.min(1.0f, alpha + 0.15f))
                : OsuPalette.withAlpha(0xFFF5F8FF, alpha * 0.95f);
        g.drawCircleOutline(cx, cy, radius, borderThickness, borderColor);

        // Сужающееся внешнее кольцо (approach circle), сходящееся ровно к границе круга в hitTimeMs
        int approachRadius = Math.max(radius, Math.round(radius * vc.approachScale()));
        if (approachRadius > radius) {
            float ringAlpha = OsuPalette.clamp01(0.30f + alpha * 0.65f);
            int ringColor = OsuPalette.withAlpha(mainColor, ringAlpha);
            g.drawCircleOutline(cx, cy, approachRadius, 2, ringColor);
        }
    }

    /**
     * Рисует направляющие точки (follow points) между кругом i и кругом i+1 одной комбо-группы.
     */
    private static void renderFollowPoints(
            FishingDrawCanvas g,
            int screenW,
            int screenH,
            int radius,
            int approachMs,
            int patternElapsedMs,
            List<OsuPatternGenerator.OsuCircle> circles,
            boolean[] resolved
    ) {
        for (int i = 0; i < circles.size() - 1; i++) {
            OsuPatternGenerator.OsuCircle c1 = circles.get(i);
            OsuPatternGenerator.OsuCircle c2 = circles.get(i + 1);
            if (c1.comboGroup() != c2.comboGroup()) continue;
            if (resolved[i + 1]) continue;

            int showStart = c2.hitTimeMs() - approachMs;
            if (patternElapsedMs < showStart || patternElapsedMs > c2.hitTimeMs()) continue;

            int x1 = OsuSessionController.toScreenX(c1.normX(), screenW, radius);
            int y1 = OsuSessionController.toScreenY(c1.normY(), screenH, radius);
            int x2 = OsuSessionController.toScreenX(c2.normX(), screenW, radius);
            int y2 = OsuSessionController.toScreenY(c2.normY(), screenH, radius);

            double dx = x2 - x1;
            double dy = y2 - y1;
            double dist = Math.sqrt(dx * dx + dy * dy);
            double pad = radius + 6.0;
            if (dist <= pad * 2.0 + 6.0) continue;

            float progress = OsuPalette.clamp01((float) (patternElapsedMs - showStart) / Math.max(1.0f, (float) approachMs));
            int dotCount = Math.max(3, Math.min(6, (int) ((dist - pad * 2.0) / 18.0)));
            int baseRgb = OsuPalette.comboMain(c1.comboGroup());

            for (int k = 0; k < dotCount; k++) {
                double frac = (k + 1.0) / (dotCount + 1.0);
                double along = pad + frac * (dist - pad * 2.0);
                int px = (int) Math.round(x1 + (dx / dist) * along);
                int py = (int) Math.round(y1 + (dy / dist) * along);

                // Точки мягко проявляются по направлению к следующему кругу
                float dotAlpha = OsuPalette.clamp01(0.22f + 0.55f * (1.0f - Math.abs(progress - (float) frac)));
                int col = OsuPalette.withAlpha(baseRgb, dotAlpha);
                g.fill(px - 1, py - 1, px + 2, py + 2, col);
            }
        }
    }
}
