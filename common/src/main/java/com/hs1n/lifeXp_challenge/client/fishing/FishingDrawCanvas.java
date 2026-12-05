package com.hs1n.lifeXp_challenge.client.fishing;

import net.minecraft.client.gui.Font;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;*/
//?}
import net.minecraft.network.chat.Component;

public interface FishingDrawCanvas {

    void fill(int x1, int y1, int x2, int y2, int color);

    void outline(int x, int y, int w, int h, int color);

    void nextTextLayer();

    void centeredText(Component text, int cx, int y, int color);

    void centeredText(String text, int cx, int y, int color);

    void text(Component text, int x, int y, int color, boolean shadow);

    void wordWrap(Component text, int x, int y, int maxWidth, int color);

    default void fillCircle(int cx, int cy, int radius, int color) {
        if (radius <= 0 || ((color >>> 24) & 0xFF) == 0) return;
        double r2 = (radius + 0.25) * (radius + 0.25);
        for (int dy = -radius; dy <= radius; dy++) {
            double rem = r2 - dy * dy;
            if (rem < 0.0) continue;
            int dx = (int) Math.floor(Math.sqrt(rem));
            fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    default void drawRing(int cx, int cy, int radius, int thickness, int color) {
        if (radius <= 0 || thickness <= 0 || ((color >>> 24) & 0xFF) == 0) return;
        int rIn = Math.max(0, radius - thickness);
        if (rIn == 0) {
            fillCircle(cx, cy, radius, color);
            return;
        }
        double rOut2 = (radius + 0.25) * (radius + 0.25);
        double rIn2 = (rIn - 0.15) * (rIn - 0.15);
        for (int dy = -radius; dy <= radius; dy++) {
            double remOut = rOut2 - dy * dy;
            if (remOut < 0.0) continue;
            int outDx = (int) Math.floor(Math.sqrt(remOut));
            double remIn = rIn2 - dy * dy;
            if (remIn <= 0.0) {
                fill(cx - outDx, cy + dy, cx + outDx + 1, cy + dy + 1, color);
            } else {
                int inDx = (int) Math.floor(Math.sqrt(remIn));
                if (outDx >= inDx) {
                    fill(cx - outDx, cy + dy, cx - inDx, cy + dy + 1, color);
                    fill(cx + inDx + 1, cy + dy, cx + outDx + 1, cy + dy + 1, color);
                }
            }
        }
    }

    default void drawArc(int cx, int cy, int radius, int thickness, float startRad, float spanRad, int color) {
        if (radius <= 0 || spanRad <= 0f || ((color >>> 24) & 0xFF) == 0) return;
        int steps = Math.max(12, (int) (radius * spanRad * 1.6f));
        int half = Math.max(1, thickness / 2);
        for (int i = 0; i <= steps; i++) {
            double angle = startRad + (spanRad * i) / steps;
            int px = cx + (int) Math.round(Math.cos(angle) * radius);
            int py = cy + (int) Math.round(Math.sin(angle) * radius);
            fill(px - half, py - half, px + half + 1, py + half + 1, color);
        }
    }

    default void drawLine(int x0, int y0, int x1, int y1, int thickness, int color) {
        int dx = x1 - x0;
        int dy = y1 - y0;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps == 0) {
            fill(x0, y0, x0 + thickness, y0 + thickness, color);
            return;
        }
        int half = thickness / 2;
        for (int i = 0; i <= steps; i++) {
            int px = x0 + (dx * i) / steps;
            int py = y0 + (dy * i) / steps;
            fill(px - half, py - half, px - half + thickness, py - half + thickness, color);
        }
    }

//? if >= 26.1 {
    static FishingDrawCanvas wrap(GuiGraphicsExtractor g, Font font) {
        return new FishingDrawCanvas() {
            @Override public void fill(int x1, int y1, int x2, int y2, int color) { g.fill(x1, y1, x2, y2, color); }
            @Override public void outline(int x, int y, int w, int h, int color) { g.outline(x, y, w, h, color); }
            @Override public void nextTextLayer() { g.nextStratum(); }
            @Override public void centeredText(Component text, int cx, int y, int color) { g.centeredText(font, text, cx, y, color); }
            @Override public void centeredText(String text, int cx, int y, int color) { g.centeredText(font, text, cx, y, color); }
            @Override public void text(Component text, int x, int y, int color, boolean shadow) { g.text(font, text, x, y, color, shadow); }
            @Override public void wordWrap(Component text, int x, int y, int maxWidth, int color) { g.textWithWordWrap(font, text, x, y, maxWidth, color); }
        };
    }
//?} else {
  /*static FishingDrawCanvas wrap(GuiGraphics g, Font font) {
        return new FishingDrawCanvas() {
            @Override public void fill(int x1, int y1, int x2, int y2, int color) { g.fill(x1, y1, x2, y2, color); }
            @Override public void outline(int x, int y, int w, int h, int color) { g.renderOutline(x, y, w, h, color); }
            @Override public void nextTextLayer() { }
            @Override public void centeredText(Component text, int cx, int y, int color) { g.drawCenteredString(font, text, cx, y, color); }
            @Override public void centeredText(String text, int cx, int y, int color) { g.drawCenteredString(font, text, cx, y, color); }
            @Override public void text(Component text, int x, int y, int color, boolean shadow) { g.drawString(font, text, x, y, color, shadow); }
            @Override public void wordWrap(Component text, int x, int y, int maxWidth, int color) { g.drawWordWrap(font, text, x, y, maxWidth, color); }
        };
    }*/
//?}
}
