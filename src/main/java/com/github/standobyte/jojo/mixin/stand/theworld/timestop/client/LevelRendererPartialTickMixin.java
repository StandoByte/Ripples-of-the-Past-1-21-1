package com.github.standobyte.jojo.mixin.stand.theworld.timestop.client;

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
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

@Mixin(LevelRenderer.class)
public class LevelRendererPartialTickMixin {

	@Shadow @Final private EntityRenderDispatcher entityRenderDispatcher;
	@Unique private boolean jojo$renderingMask = false;
	@Unique private static final MultiBufferSource.BufferSource jojo$maskBufferSource = MultiBufferSource.immediate(new ByteBufferBuilder(1536));

	@ModifyVariable(method = "renderSnowAndRain", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float weatherChangePartialTick(float partialTick) {
		if (TimeStopClientState.isTimeStopped) {
			return Mth.lerp(TimeStopClientState.timeScale, 1.0F, partialTick);
		}
		return partialTick;
	}

	@ModifyVariable(method = "renderClouds", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float cloudsChangePartialTick(float partialTick) {
		if (TimeStopClientState.isTimeStopped) {
			return Mth.lerp(TimeStopClientState.timeScale, 1.0F, partialTick);
		}
		return partialTick;
	}

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	public void cancelTickCountIncrement(CallbackInfo ci) {
		if (TimeStopClientState.isTimeStopped && TimeStopClientState.timeScale <= 0.05F) {
			ci.cancel();
		}
	}

	@ModifyVariable(method = "renderEntity", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	public float partialTick(float partialTick, 
			Entity entity, double camX, double camY, double camZ, 
			float partialTick_, PoseStack poseStack, MultiBufferSource bufferSource) {
		if (TimeStopClientState.isEntityFrozen(entity)) {
			return TimeStopClientState.partialTick;
		}
		if (TimeStopClientState.isTimeStopped && !TimeStopClientState.shouldRenderInColorMask(entity)) {
			return partialTick * TimeStopClientState.timeScale;
		}
		return partialTick;
	}

	@Inject(method = "renderEntity", at = @At("TAIL"))
	private void captureUnfrozenEntityMask(Entity entity, double camX, double camY, double camZ,
			float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, CallbackInfo ci) {
		if (jojo$renderingMask || !TimeStopClientState.isTimeStopped) return;
		if (!TimeStopClientState.shouldRenderInColorMask(entity)) return;

		jojo$renderingMask = true;
		try {
			Minecraft mc = Minecraft.getInstance();
			RenderTarget mainTarget = mc.getMainRenderTarget();
			RenderTarget maskTarget = TimeStopShader.getOrCreateMaskTarget();

			maskTarget.copyDepthFrom(mainTarget);
			maskTarget.bindWrite(false);

			double x = Mth.lerp(partialTick, entity.xOld, entity.getX()) - camX;
			double y = Mth.lerp(partialTick, entity.yOld, entity.getY()) - camY;
			double z = Mth.lerp(partialTick, entity.zOld, entity.getZ()) - camZ;
			float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());

			int light = entityRenderDispatcher.getPackedLightCoords(entity, partialTick);
			entityRenderDispatcher.render(entity, x, y, z, yaw, partialTick, poseStack, jojo$maskBufferSource, light);
			jojo$maskBufferSource.endBatch();

			TimeStopShader.markMaskDirty();
			mainTarget.bindWrite(false);
		}
		finally {
			jojo$renderingMask = false;
		}
	}
}
