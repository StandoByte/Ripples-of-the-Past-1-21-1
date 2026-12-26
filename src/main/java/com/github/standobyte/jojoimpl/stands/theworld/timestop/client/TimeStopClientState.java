package com.github.standobyte.jojoimpl.stands.theworld.timestop.client;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.TimeStopEffect;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.level.TimeStopClientLevelTracker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = JojoMod.MOD_ID, value = Dist.CLIENT)
public class TimeStopClientState {
	public static float partialTick = 0.0F;
	public static float timeScale = 1.0F;
	public static boolean isTimeStopped;
	public static boolean isCameraEntityFrozen;
	public static boolean canSeeInStoppedTime;
	public static TimeStopClientLevelTracker levelTimeStops = new TimeStopClientLevelTracker();

	public static boolean isEntityFrozen(Entity entity) {
		if (isTimeStopped && !canSeeInStoppedTime) {
			return entity != Minecraft.getInstance().player;
		}
		return TimeStopEffect.getIsFrozenInTime(entity);
	}

	public static boolean shouldRenderInColorMask(Entity entity) {
		if (isTimeStopped && !canSeeInStoppedTime) {
			return false;
		}
		if (!(entity instanceof LivingEntity living) || TimeStopEffect.getIsFrozenInTime(living)) {
			return false;
		}

		if (TimeStopEffect.getCanSeeInTimeStopVar(living)) {
			return true;
		}

		LivingEntity owner = StandUtil.getStandUser(living);
		return owner != living && !TimeStopEffect.getIsFrozenInTime(owner) && TimeStopEffect.getCanSeeInTimeStopVar(owner);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void tick(ClientTickEvent.Pre event) {
		Minecraft mc = Minecraft.getInstance();
		Entity entity = mc.cameraEntity;
		if (entity == null) entity = mc.player;
		isTimeStopped = entity != null && TimeStopEffect.getIsInsideTimeStop(entity);
		isCameraEntityFrozen = isTimeStopped && TimeStopEffect.getIsFrozenInTime(entity);
		canSeeInStoppedTime = isTimeStopped && TimeStopEffect.getCanSeeInTimeStopVar(entity);

		if (isTimeStopped && !canSeeInStoppedTime) {
			partialTick = 0.0F;
		}
		else {
			partialTick = 1.0F;
		}

		if (!isTimeStopped) {
			timeScale = 1.0F;
		}

		if (levelTimeStops.dimension != null) {
			ResourceKey<Level> curDimension = mc.level != null ? mc.level.dimension() : null;
			if (curDimension == null || curDimension != levelTimeStops.dimension) {
				levelTimeStops.clear();
			}
		}
	}

	public static boolean addParticleInStoppedTime(Particle particle) {
		Class<?> particleClass = particle.getClass();
		return particleClass == TerrainParticle.class;
	}

}
