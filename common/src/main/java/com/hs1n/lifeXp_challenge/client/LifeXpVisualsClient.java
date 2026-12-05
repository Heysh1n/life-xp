package com.hs1n.lifeXp_challenge.client;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.item.DynamicXpBottleItem;
import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
//?} else {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;*/
//?}
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;

public final class LifeXpVisualsClient {

//? if >= 26.1 {
    public static final Identifier VIGNETTE =
            Identifier.fromNamespaceAndPath(LifeXpChallenge.MOD_ID, "textures/gui/vignette.png");
//?} else {
  /*public static final ResourceLocation VIGNETTE =
            ResourceLocation.fromNamespaceAndPath(LifeXpChallenge.MOD_ID, "textures/gui/vignette.png");*/
//?}

    public static final int ARGB_MASK = 0xFF000000;

    private LifeXpVisualsClient() {}

    public static void register() {
        ClientGuiEvent.RENDER_HUD.register(LifeXpVisualsClient::renderVignette);
        ClientTickEvent.CLIENT_POST.register(LifeXpVisualsClient::onClientTick);
    }

    public static int getBottleFluidColor(ItemStack stack) {
        return ARGB_MASK | (DynamicXpBottleItem.getXpColor(stack) & 0x00FFFFFF);
    }

    public static int getBottleColor(ItemStack stack, int tintIndex) {
        return tintIndex == 0 ? getBottleFluidColor(stack) : (ARGB_MASK | 0x00FFFFFF);
    }

//? if >= 26.2 {
    private static boolean isVignetteHidden(Minecraft mc) {
        return mc.player == null || mc.gui.hud.isHidden();
    }
//?} else {
  /*private static boolean isVignetteHidden(Minecraft mc) {
        return mc.player == null;
    }*/
//?}

//? if >= 26.1 {
    private static void renderVignette(GuiGraphicsExtractor guiGraphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (isVignetteHidden(mc)) return;

        LocalPlayer player = mc.player;
        if (player.isSpectator() || player.isCreative() || player.isDeadOrDying()) return;

        float halfCap = ClientNetworkingHelper.getEffectiveMaxLevel() * 0.5F;
        float alpha = Math.clamp(1.0F - (player.experienceLevel / halfCap), 0.0F, 1.0F);
        if (alpha <= 0.001F) return;

        int w = guiGraphics.guiWidth();
        int h = guiGraphics.guiHeight();
        int color = (Math.clamp((int) (alpha * 255.0F), 0, 255) << 24) | 0x00FFFFFF;
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0.0F, 0.0F, w, h, w, h, color);
    }
//?}

//? if == 1.21.4 {
    /*private static void renderVignette(GuiGraphics guiGraphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        LocalPlayer player = mc.player;
        if (player.isSpectator() || player.isCreative() || player.isDeadOrDying()) return;

        float halfCap = ClientNetworkingHelper.getEffectiveMaxLevel() * 0.5F;
        float alpha = Math.clamp(1.0F - (player.experienceLevel / halfCap), 0.0F, 1.0F);
        if (alpha <= 0.001F) return;

        int w = guiGraphics.guiWidth();
        int h = guiGraphics.guiHeight();
        int color = (Math.clamp((int) (alpha * 255.0F), 0, 255) << 24) | 0x00FFFFFF;
        guiGraphics.blit(net.minecraft.client.renderer.RenderType::guiTextured, VIGNETTE, 0, 0, 0.0F, 0.0F, w, h, w, h, color);
    }*/
//?}

//? if <= 1.21.1 {
    /*private static void renderVignette(GuiGraphics guiGraphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        LocalPlayer player = mc.player;
        if (player.isSpectator() || player.isCreative() || player.isDeadOrDying()) return;

        float halfCap = ClientNetworkingHelper.getEffectiveMaxLevel() * 0.5F;
        float alpha = Math.clamp(1.0F - (player.experienceLevel / halfCap), 0.0F, 1.0F);
        if (alpha <= 0.001F) return;

        int w = guiGraphics.guiWidth();
        int h = guiGraphics.guiHeight();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, alpha);
        guiGraphics.blit(VIGNETTE, 0, 0, 0, 0, w, h, w, h);
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }*/
//?}

    private static void onClientTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;

        LocalPlayer player = mc.player;
        if (!player.isLocalPlayer() || player.isSpectator() || player.isCreative() || player.isDeadOrDying()) return;

        float threshold = ClientNetworkingHelper.getEffectiveMaxLevel() * 0.1F;
        if (player.experienceLevel >= threshold) return;
        if (player.getRandom().nextFloat() > 0.30F) return;

        int count = 1 + player.getRandom().nextInt(2);
        for (int i = 0; i < count; i++) {
            double ox = (player.getRandom().nextDouble() - 0.5) * 3.0;
            double oy = player.getRandom().nextDouble() * 2.0;
            double oz = (player.getRandom().nextDouble() - 0.5) * 3.0;
            mc.level.addParticle(ParticleTypes.ASH, player.getX() + ox, player.getY() + oy, player.getZ() + oz, 0.0, 0.0, 0.0);
        }
    }
}
