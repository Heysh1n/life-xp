package com.hs1n.lifeXp_challenge.client.fishing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.Random;

public final class ReelController {

    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private final Random rng;
    private final float catchZone;
    private final float fishSpeed;
    private final float tensionRate;
    private final int maxDurationMs;

    private final long startNano;
    private long lastUpdateNano;

    public float fishY = 0.50f;
    private float fishTargetY = 0.50f;
    private float fishMoveTimer = 0.8f;

    public float zoneY;
    private float zoneVel = 0f;

    public float reelProgress = 0.18f;
    public float tension = 0.10f;
    public float reelAngle = 0f;

    public boolean surging = false;
    private float surgeCooldown;
    private float surgeRemaining = 0f;
    public float strikeArcStart = 0f;
    public float strikeArcSpan = 1.15f;

    public int strikesLanded = 0;
    public int strikesMissed = 0;
    private boolean perfect = true;

    public String feedbackKey = "";
    public int feedbackColor = 0xFFFFFFFF;
    public long feedbackUntilMs = 0L;

    private boolean finished = false;
    private boolean caught = false;

    public ReelController(long seed, float catchZone, float fishSpeed, float tensionRate, int maxDurationMs) {
        this.rng = new Random(seed);
        this.catchZone = Math.max(0.14f, Math.min(0.60f, catchZone));
        this.fishSpeed = Math.max(0.35f, fishSpeed);
        this.tensionRate = Math.max(0.35f, tensionRate);
        this.maxDurationMs = Math.max(8000, maxDurationMs);
        this.zoneY = Math.max(0f, 0.50f - this.catchZone * 0.5f);
        this.surgeCooldown = 2.6f + rng.nextFloat() * 1.4f;
        this.startNano = System.nanoTime();
        this.lastUpdateNano = this.startNano;
    }

    public int elapsedMs() {
        return (int) ((System.nanoTime() - startNano) / 1_000_000L);
    }

    public int remainingMs() {
        return Math.max(0, maxDurationMs - elapsedMs());
    }

    public float catchZoneSize() {
        return catchZone;
    }

    public boolean isFishInZone() {
        return fishY >= zoneY && fishY <= zoneY + catchZone;
    }

    public boolean isFinished() {
        return finished;
    }

    public boolean isCaught() {
        return caught;
    }

    public boolean isPerfect() {
        return perfect && strikesMissed == 0;
    }

    public void update(boolean holdingSpace) {
        if (finished) return;

        long now = System.nanoTime();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastUpdateNano) / 1_000_000_000f));
        lastUpdateNano = now;

        if (elapsedMs() >= maxDurationMs) {
            finished = true;
            caught = false;
            return;
        }

        updateFish(dt);
        updateCatchZone(dt, holdingSpace);
        updateSurge(dt);
        updateProgressAndTension(dt, holdingSpace);
    }

    public void onSpaceTap() {
        if (finished || !surging) return;

        if (isAngleInArc(reelAngle, strikeArcStart, strikeArcSpan)) {
            strikesLanded++;
            reelProgress = Math.min(1.0f, reelProgress + 0.14f);
            tension = Math.max(0.0f, tension - 0.30f);
            surging = false;
            surgeCooldown = Math.max(2.6f, 4.8f - fishSpeed * 0.8f) + rng.nextFloat() * 1.8f;
            showFeedback("lifexp.fishing.strike.hit", 0xFFFFD700);
            playUiSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.35f, 0.65f);
        } else {
            strikesMissed++;
            perfect = false;
            tension = Math.min(1.0f, tension + 0.15f);
            showFeedback("lifexp.fishing.strike.miss", 0xFFFF5555);
            playUiSound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f, 0.55f);
        }
    }

    private void updateFish(float dt) {
        fishMoveTimer -= dt;
        if (fishMoveTimer <= 0f) {
            float jump = (surging ? 0.55f : 0.38f) * (0.6f + rng.nextFloat() * 0.7f);
            float dir = rng.nextBoolean() ? 1f : -1f;
            fishTargetY = clamp(fishY + dir * jump, 0.06f, 0.94f);
            fishMoveTimer = Math.max(0.35f, (surging ? 0.65f : 1.25f) / fishSpeed) + rng.nextFloat() * 0.45f;
        }

        float moveSpeed = (surging ? 0.95f : 0.55f) * fishSpeed;
        float delta = fishTargetY - fishY;
        float step = Math.signum(delta) * Math.min(Math.abs(delta), moveSpeed * dt);
        fishY = clamp(fishY + step, 0.04f, 0.96f);
    }

    private void updateCatchZone(float dt, boolean holdingSpace) {
        float accel = holdingSpace ? 2.55f : -2.15f;
        zoneVel = clamp(zoneVel + accel * dt, -1.25f, 1.25f);
        zoneY += zoneVel * dt;

        float maxZoneY = 1.0f - catchZone;
        if (zoneY < 0f) {
            zoneY = 0f;
            zoneVel = -zoneVel * 0.25f;
        } else if (zoneY > maxZoneY) {
            zoneY = maxZoneY;
            zoneVel = -zoneVel * 0.25f;
        }
    }

    private void updateSurge(float dt) {
        if (surging) {
            surgeRemaining -= dt;
            if (surgeRemaining <= 0f) {
                surging = false;
                surgeCooldown = Math.max(2.8f, 5.2f - fishSpeed * 0.8f) + rng.nextFloat() * 1.8f;
            }
        } else {
            surgeCooldown -= dt;
            if (surgeCooldown <= 0f) {
                surging = true;
                surgeRemaining = 2.6f;
                strikeArcSpan = clamp(1.28f - (fishSpeed - 0.6f) * 0.22f, 0.82f, 1.32f);
                strikeArcStart = normalizeAngle(reelAngle + 1.35f + rng.nextFloat() * 2.2f);
                playUiSound(SoundEvents.FISHING_BOBBER_SPLASH, 1.2f, 0.45f);
            }
        }
    }

    private void updateProgressAndTension(float dt, boolean holdingSpace) {
        boolean inZone = isFishInZone();

        float spinSpeed = surging ? 3.2f : (inZone ? 2.3f : 0.7f);
        reelAngle = normalizeAngle(reelAngle + spinSpeed * dt);

        if (inZone) {
            reelProgress = Math.min(1.0f, reelProgress + (surging ? 0.09f : 0.135f) * dt);
        } else {
            reelProgress = Math.max(0.0f, reelProgress - 0.055f * dt);
        }

        if (holdingSpace) {
            float load = (surging ? 0.36f : (inZone ? 0.11f : 0.22f)) * tensionRate;
            tension = Math.min(1.0f, tension + load * dt);
        } else {
            tension = Math.max(0.0f, tension - 0.30f * dt);
        }

        if (tension >= 0.90f) {
            perfect = false;
        }

        if (tension >= 1.0f) {
            finished = true;
            caught = false;
        } else if (reelProgress >= 1.0f) {
            finished = true;
            caught = true;
        }
    }

    private void showFeedback(String key, int color) {
        this.feedbackKey = key;
        this.feedbackColor = color;
        this.feedbackUntilMs = elapsedMs() + 750L;
    }

    private static void playUiSound(net.minecraft.sounds.SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private static boolean isAngleInArc(float angle, float start, float span) {
        float diff = normalizeAngle(angle - start);
        return diff <= span;
    }

    private static float normalizeAngle(float angle) {
        float a = angle % TWO_PI;
        return a < 0f ? a + TWO_PI : a;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
