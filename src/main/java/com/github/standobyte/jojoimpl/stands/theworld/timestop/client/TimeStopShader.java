package com.github.standobyte.jojoimpl.stands.theworld.timestop.client;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

import com.github.standobyte.jojo.client.CustomLevelRenderStages;
import com.github.standobyte.jojo.client.shader.core.ManualInitPostChain;
import com.github.standobyte.jojo.client.shader.core.RotpShader;
import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

public class TimeStopShader extends RotpShader {
	public static final ResourceLocation SHADER_PATH = JojoMod.resLoc("time_stop");
	protected ManualInitPostChain glslShaderChain;

	private static RenderTarget unfrozenMaskTarget;
	private static boolean maskHasData = false;
	private static boolean maskClearedThisFrame = false;

	private static final float RAINBOW_WAVE_TICKS = 43.0F;
	private static final float FADE_OUT_TICKS = 12.0F;

	private float rainbowWaveTicks = -1.0F;
	private float fadeOutTicks = -1.0F;

	private boolean sawTimeStopActive = false;

	private int sourceEntityId = -1;
	private Vec3 sourcePosition;

	private final Matrix4f savedModelViewMatrix = new Matrix4f();
	private final Matrix4f savedProjectionMatrix = new Matrix4f();
	private boolean hasSavedWorldMatrices = false;

	public TimeStopShader() {
		NeoForge.EVENT_BUS.register(this);
	}

	public static RenderTarget getOrCreateMaskTarget() {
		Minecraft mc = Minecraft.getInstance();
		int w = mc.getWindow().getWidth();
		int h = mc.getWindow().getHeight();
		if (unfrozenMaskTarget == null) {
			unfrozenMaskTarget = new TextureTarget(w, h, true, Minecraft.ON_OSX);
			unfrozenMaskTarget.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
		}
		else if (unfrozenMaskTarget.width != w || unfrozenMaskTarget.height != h) {
			unfrozenMaskTarget.resize(w, h, Minecraft.ON_OSX);
		}
		if (!maskClearedThisFrame) {
			unfrozenMaskTarget.clear(Minecraft.ON_OSX);
			maskClearedThisFrame = true;
			maskHasData = false;
		}
		return unfrozenMaskTarget;
	}

	public static void markMaskDirty() {
		maskHasData = true;
	}

	public void set(ManualInitPostChain postChain) {
		set(postChain, -1, null, 100, false);
	}

	public void set(ManualInitPostChain postChain, int userId, Vec3 userPosition, boolean restartWave) {
		set(postChain, userId, userPosition, 100, restartWave);
	}

	public void set(ManualInitPostChain postChain, int userId, Vec3 userPosition, int tsDurationTicks, boolean restartWave) {
		this.glslShaderChain = postChain;
		this.sourceEntityId = userId;
		this.sourcePosition = userPosition;

		if (postChain != null) {
			this.fadeOutTicks = -1.0F;
			if (restartWave) {
				this.sawTimeStopActive = false;
				TimeStopClientState.timeScale = 1.0F;
			}
			Minecraft mc = Minecraft.getInstance();
			postChain.resize(mc.getWindow().getWidth(), mc.getWindow().getHeight());
			RenderTarget mask = getOrCreateMaskTarget();
			for (var pass : postChain.passes) {
				pass.addAuxAsset("MaskSampler", mask::getColorTextureId, mask.width, mask.height);
			}
			if (restartWave || rainbowWaveTicks < 0.0F) {
				rainbowWaveTicks = 0.0F;
			}
		}
	}

	public void startFadeOut() {
		if (glslShaderChain != null && fadeOutTicks < 0.0F) {
			this.fadeOutTicks = FADE_OUT_TICKS;
		}
	}

	@Override
	public void loadPostShader(ResourceManager resourceManager) {
	}

	@Override
	public void resize(int width, int height) {
		if (glslShaderChain != null) {
			glslShaderChain.resize(width, height);
		}
		if (unfrozenMaskTarget != null) {
			unfrozenMaskTarget.resize(width, height, Minecraft.ON_OSX);
		}
	}

	@Override
	public void close() {
		glslShaderChain = null;
		rainbowWaveTicks = -1.0F;
		fadeOutTicks = -1.0F;
		TimeStopClientState.timeScale = 1.0F;
		sawTimeStopActive = false;
		sourceEntityId = -1;
		sourcePosition = null;
		hasSavedWorldMatrices = false;
		maskClearedThisFrame = false;
		if (unfrozenMaskTarget != null) {
			unfrozenMaskTarget.clear(Minecraft.ON_OSX);
			maskHasData = false;
		}
	}

	private Entity resolveStandOrUser(Entity source) {
		if (source instanceof StandEntity) {
			return source;
		}
		if (source instanceof LivingEntity living) {
			StandEntity stand = StandUtil.getSummonedStand(living);
			if (stand != null) {
				return stand;
			}
		}
		return source;
	}

	@SubscribeEvent
	public void onRenderLevelStage(RenderLevelStageEvent event) {
		if (glslShaderChain != null && event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
			savedModelViewMatrix.set(event.getModelViewMatrix());
			savedProjectionMatrix.set(event.getProjectionMatrix());
			hasSavedWorldMatrices = true;
		}
	}

	private Vec2 getScreenOrigin(Minecraft mc, float partialTick) {
		if (mc.options.getCameraType().isFirstPerson() && mc.cameraEntity != null) {
			int camId = mc.cameraEntity.getId();
			if (camId == sourceEntityId) {
				return new Vec2(0.5F, 0.5F);
			}
			if (mc.level != null && sourceEntityId >= 0) {
				Entity source = mc.level.getEntity(sourceEntityId);
				Entity resolved = source != null ? resolveStandOrUser(source) : null;
				if (resolved != null && camId == resolved.getId()) {
					return new Vec2(0.5F, 0.5F);
				}
				if (source instanceof LivingEntity living && StandUtil.getStandUser(living) == mc.cameraEntity) {
					return new Vec2(0.5F, 0.5F);
				}
			}
		}

		Entity targetEntity = null;
		if (mc.level != null && sourceEntityId >= 0) {
			Entity source = mc.level.getEntity(sourceEntityId);
			if (source != null) {
				targetEntity = resolveStandOrUser(source);
			}
		}

		Vec3 worldPos = sourcePosition;
		if (targetEntity != null) {
			worldPos = targetEntity.getEyePosition(partialTick);
		}

		Camera camera = mc.gameRenderer.getMainCamera();
		if (worldPos == null || camera == null) {
			return new Vec2(0.5F, 0.5F);
		}

		Vec3 camPos = camera.getPosition();
		Vector4f clipPos = new Vector4f(
				(float) (worldPos.x - camPos.x),
				(float) (worldPos.y - camPos.y),
				(float) (worldPos.z - camPos.z),
				1.0F
		);

		if (hasSavedWorldMatrices) {
			clipPos.mul(savedModelViewMatrix);
			clipPos.mul(savedProjectionMatrix);
		}
		else {
			Quaternionf invCamRot = camera.rotation().conjugate(new Quaternionf());
			Matrix4f viewMatrix = new Matrix4f().rotation(invCamRot);
			clipPos.mul(viewMatrix);
			clipPos.mul(RenderSystem.getProjectionMatrix());
		}

		float w = Math.abs(clipPos.w) >= 0.001F ? clipPos.w : 0.001F;
		float x = (clipPos.x / w) * 0.5F + 0.5F;
		float y = (clipPos.y / w) * 0.5F + 0.5F;

		if (clipPos.w < 0.0F) {
			x = 1.0F - x;
			y = 1.0F - y;
		}

		return new Vec2(x, y);
	}

	@SubscribeEvent
	public void onRenderFramePre(RenderFrameEvent.Pre event) {
		maskClearedThisFrame = false;
		if (unfrozenMaskTarget != null && (maskHasData || TimeStopClientState.isTimeStopped || glslShaderChain != null)) {
			unfrozenMaskTarget.clear(Minecraft.ON_OSX);
			Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
			maskHasData = false;
			maskClearedThisFrame = true;
		}
	}

	@Override
	public void frameRenderCallback(RenderLevelStageEvent.Stage stage) {
		if (glslShaderChain != null && stage == CustomLevelRenderStages.BEFORE_SPECTATOR_SHADER) {
			Minecraft mc = Minecraft.getInstance();
			float deltaTicks = mc.getTimer().getGameTimeDeltaTicks();
			float partialTick = mc.getTimer().getGameTimeDeltaPartialTick(false);

			if (rainbowWaveTicks >= 0.0F && rainbowWaveTicks < RAINBOW_WAVE_TICKS) {
				rainbowWaveTicks = Math.min(RAINBOW_WAVE_TICKS, rainbowWaveTicks + deltaTicks);
			}
			if (fadeOutTicks > 0.0F) {
				fadeOutTicks = Math.max(0.0F, fadeOutTicks - deltaTicks);
			}

			if (rainbowWaveTicks >= 0.0F) {
				float freezePoint = RAINBOW_WAVE_TICKS * 0.55F;
				if (rainbowWaveTicks < freezePoint) {
					float p = rainbowWaveTicks / freezePoint;
					TimeStopClientState.timeScale = (float) Math.pow(1.0F - p, 2.0);
				}
				else {
					TimeStopClientState.timeScale = 0.0F;
				}
			}
			else {
				TimeStopClientState.timeScale = 0.0F;
			}

			Vec2 origin = getScreenOrigin(mc, partialTick);
			float tsTicksVal = Math.max(0.0F, rainbowWaveTicks);
			float tsLengthFlag = fadeOutTicks >= 0.0F ? (tsTicksVal + fadeOutTicks) : 1000.0F;
			float fadeLength = fadeOutTicks >= 0.0F ? FADE_OUT_TICKS : 0.0F;

			for (var pass : glslShaderChain.passes) {
				pass.getEffect().safeGetUniform("TSTicks").set(tsTicksVal);
				pass.getEffect().safeGetUniform("TSLength").set(tsLengthFlag);
				pass.getEffect().safeGetUniform("TSEffectLength").set(RAINBOW_WAVE_TICKS);
				pass.getEffect().safeGetUniform("FadeInLength").set(fadeLength);
				pass.getEffect().safeGetUniform("CenterScreenCoord").set(origin.x, origin.y);
			}

			RenderSystem.disableBlend();
			RenderSystem.disableDepthTest();
			RenderSystem.resetTextureMatrix();
			glslShaderChain.process(partialTick);

			if (unfrozenMaskTarget != null && maskHasData) {
				unfrozenMaskTarget.clear(Minecraft.ON_OSX);
				maskHasData = false;
			}
			mc.getMainRenderTarget().bindWrite(true);
		}
	}

	@SubscribeEvent
	public void clientTick(ClientTickEvent.Pre event) {
		if (glslShaderChain != null) {
			if (TimeStopClientState.isTimeStopped) {
				sawTimeStopActive = true;
			}
			if (fadeOutTicks == 0.0F) {
				close();
			}
			else if (sawTimeStopActive && !TimeStopClientState.isTimeStopped && fadeOutTicks < 0.0F) {
				startFadeOut();
			}
			else if (!sawTimeStopActive && rainbowWaveTicks >= RAINBOW_WAVE_TICKS + 40.0F) {
				close();
			}
		}
	}
}
