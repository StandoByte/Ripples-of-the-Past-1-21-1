package com.github.standobyte.jojoimpl.stands.theworld.timestop.client;

import com.github.standobyte.jojoimpl.stands.theworld.timestop.TimeStopEffect;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

public class TimeStopFrozenFrame {
    private static RenderTarget frozenTarget;
    private static boolean hasCapturedFrame = false;

    public static boolean shouldFreezeScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.player.isAlive()) {
            reset();
            return false;
        }
        if (TimeStopClientState.canSeeInStoppedTime || TimeStopEffect.canEntitySeeInStoppedTime(mc.player)) {
            reset();
            return false;
        }
        boolean frozen = TimeStopClientState.isTimeStopped;
        if (!frozen) {
            reset();
        }
        return frozen;
    }

    public static boolean isFrameReady() {
        return hasCapturedFrame && frozenTarget != null;
    }

    public static void captureFromMainTarget() {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        if (main == null || main.width <= 0 || main.height <= 0) {
            return;
        }

        if (frozenTarget == null || frozenTarget.width != main.width || frozenTarget.height != main.height) {
            if (frozenTarget != null) {
                frozenTarget.destroyBuffers();
            }
            frozenTarget = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        }

        GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
        GlStateManager._glBindFramebuffer(36009, frozenTarget.frameBufferId);
        GlStateManager._glBlitFrameBuffer(
                0, 0, main.width, main.height,
                0, 0, frozenTarget.width, frozenTarget.height,
                16384, 9728
        );
        main.bindWrite(false);
        hasCapturedFrame = true;
    }

    public static void renderFrozenToMainTarget() {
        if (frozenTarget == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        main.bindWrite(false);

        int width = main.width;
        int height = main.height;

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.viewport(0, 0, width, height);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, frozenTarget.getColorTextureId());

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buffer.addVertex(0.0F, height, 0.0F).setUv(0.0F, 0.0F).setColor(255, 255, 255, 255);
        buffer.addVertex(width, height, 0.0F).setUv(1.0F, 0.0F).setColor(255, 255, 255, 255);
        buffer.addVertex(width, 0.0F, 0.0F).setUv(1.0F, 1.0F).setColor(255, 255, 255, 255);
        buffer.addVertex(0.0F, 0.0F, 0.0F).setUv(0.0F, 1.0F).setColor(255, 255, 255, 255);
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    public static void reset() {
        hasCapturedFrame = false;
    }
}
