package com.github.standobyte.jojo.mixin.stand.theworld.timestop.client;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojoimpl.stands.theworld.timestop.client.TimeStopClientState;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.client.TimeStopShader;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

@Mixin(value = GameRenderer.class)
public abstract class GameRendererPartialTickMixin {
	@Shadow @Final Minecraft minecraft;
	@Unique private boolean jojo$renderingHandMask = false;

	@Shadow
	protected abstract void renderItemInHand(Camera camera, float partialTick, Matrix4f projectionMatrix);

	@ModifyVariable(method = "renderItemInHand", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float armRenderChangePartialTick(float partialTick) {
		if (TimeStopClientState.isCameraEntityFrozen) {
			return TimeStopClientState.partialTick;
		}
		return partialTick;
	}

	@Inject(method = "renderItemInHand", at = @At("TAIL"))
	private void captureFirstPersonHandMask(Camera camera, float partialTick, Matrix4f projectionMatrix, CallbackInfo ci) {
		if (jojo$renderingHandMask || !TimeStopClientState.isTimeStopped) return;
		if (TimeStopClientState.isCameraEntityFrozen) return;

		jojo$renderingHandMask = true;
		try {
			RenderTarget mainTarget = minecraft.getMainRenderTarget();
			RenderTarget maskTarget = TimeStopShader.getOrCreateMaskTarget();

			maskTarget.bindWrite(false);
			RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);

			this.renderItemInHand(camera, partialTick, projectionMatrix);

			TimeStopShader.markMaskDirty();
			mainTarget.bindWrite(false);
		}
		finally {
			jojo$renderingHandMask = false;
		}
	}
}
