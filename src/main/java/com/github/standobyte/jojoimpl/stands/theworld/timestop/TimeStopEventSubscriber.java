package com.github.standobyte.jojoimpl.stands.theworld.timestop;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.powersystem.Power;
import com.github.standobyte.jojo.powersystem.PowerClass;

import net.minecraft.client.Minecraft;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = JojoMod.MOD_ID)
public class TimeStopEventSubscriber {

	private static final Map<UUID, PendingTimeStopDamage> PENDING_TS_DAMAGE = new ConcurrentHashMap<>();

	private static class PendingTimeStopDamage {
		float totalDamage;
		DamageSource lastSource;

		PendingTimeStopDamage(float totalDamage, DamageSource lastSource) {
			this.totalDamage = totalDamage;
			this.lastSource = lastSource;
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onFrozenEntityDamaged(LivingIncomingDamageEvent event) {
		LivingEntity target = event.getEntity();
		if (target.level().isClientSide()) {
			return;
		}
		if (TimeStopEffect.getIsFrozenInTime(target)) {
			float amount = event.getAmount();
			if (amount > 0.0F) {
				DamageSource source = event.getSource();
				PENDING_TS_DAMAGE.compute(target.getUUID(), (uuid, existing) -> {
					if (existing == null) {
						return new PendingTimeStopDamage(amount, source);
					}
					existing.totalDamage += amount;
					existing.lastSource = source;
					return existing;
				});
				target.invulnerableTime = 0;
			}
			event.setCanceled(true);
		}
	}

	public static void releasePendingDamage(Entity entity) {
		if (entity instanceof LivingEntity living && !living.level().isClientSide()) {
			PendingTimeStopDamage pending = PENDING_TS_DAMAGE.remove(living.getUUID());
			if (pending != null && pending.totalDamage > 0.0F && living.isAlive()) {
				living.invulnerableTime = 0;
				DamageSource source = pending.lastSource != null
						? pending.lastSource
						: living.damageSources().generic();
				living.hurt(source, pending.totalDamage);
			}
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void cancelEntityTick(EntityTickEvent.Pre event) {
		Entity entity = event.getEntity();
		boolean isStoppedInTime = TimeStopEffect.getIsFrozenInTime(entity);
		if (isStoppedInTime) {
			entity.tickCount--;
			event.setCanceled(true);
			tickInTimeStopAnyway(entity);
		}
	}
	
	public static void tickInTimeStopAnyway(Entity entity) {
		LivingEntity asLiving = entity instanceof LivingEntity living ? living : null;
		if (!entity.level().isClientSide()) {
			if (asLiving != null) {
				if (entity.invulnerableTime > 0) {
					entity.invulnerableTime--;
				}
			}
			else if (entity instanceof ItemEntity itemEntity) {
				if (itemEntity.pickupDelay > 0 && itemEntity.pickupDelay != 32767) {
					--itemEntity.pickupDelay;
				}
			}
		}
		
		if (asLiving != null) {
			for (PowerClass<?> powerClass : PowerClass.values()) {
				Power<?> power = powerClass.get(asLiving);
				if (power != null) {
					power.alwaysTick();
				}
			}
		}
		
		if (entity instanceof TickEntityInTimeStop e) {
			e.tickInTimeStop();
		}
	}
	

	@EventBusSubscriber(modid = JojoMod.MOD_ID, value = Dist.CLIENT)
	public static class ClientEvents {
		
		@SubscribeEvent(priority = EventPriority.HIGHEST)
		public static void cancelMouseKeybinds(InteractionKeyMappingTriggered event) {
			Player player = Minecraft.getInstance().player;
			if (player != null && TimeStopEffect.getIsFrozenInTime(player)) {
				event.setCanceled(true);
				event.setSwingHand(false);
			}
		}
		
		@SubscribeEvent(priority = EventPriority.HIGHEST)
		public static void noMouseTurn(CalculatePlayerTurnEvent event) {
			Player player = Minecraft.getInstance().player;
			if (player != null && TimeStopEffect.getIsFrozenInTime(player)) {
				event.setMouseSensitivity(-1f / 3);
			}
		}
	}
	
}
