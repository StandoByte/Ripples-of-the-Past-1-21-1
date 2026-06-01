package com.github.standobyte.jojo.subsystems.entity_playerwrapper;

import java.util.List;
import java.util.Map;

import com.google.common.collect.Lists;

import net.minecraft.Util;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;

/* Player-specific tick stuff:
 *   Food data / HP and saturation regen in Peaceful
 *   Item and XP pickup
 *   Item cooldowns
 *   Inventory items (compass/map)
 *   Player-specific status effects (Hunger/Saturation)
 *   TURTLE FUCKING HELMET
 */
public class TickWrappedPlayerEntity {
	
	public static void thisShouldTickForLivingEntitiesAndNotJustPlayers(LivingEntity entity) {
		Level level = entity.level();
		if (level != null) {
			ItemStack headItem = entity.getItemBySlot(EquipmentSlot.HEAD);
			if (headItem.is(Items.TURTLE_HELMET) && !entity.isEyeInFluid(FluidTags.WATER)) {
				entity.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0, false, false, true));
			}
		}
	}
	
	public static void tickPlayerSpecificVanillaEffects(Player wrappedPlayer, LivingEntity entity) {
		Map<Holder<MobEffect>, MobEffectInstance> effects = entity.getActiveEffectsMap();

		for (var effectEntry : effects.entrySet()) {
			Holder<MobEffect> effectType = effectEntry.getKey();
			if (
					effectType.is(MobEffects.HUNGER)
					|| effectType.is(MobEffects.SATURATION)
					/*|| effectType.is(MobEffects.BAD_OMEN)*/ /*needs to be removed properly when it triggers*/) {
				MobEffectInstance effect = effectEntry.getValue();
				boolean hasRemainingDuration = effect.isInfiniteDuration() || effect.duration > 0;
				if (hasRemainingDuration) {
					int i = effect.isInfiniteDuration() ? entity.tickCount : effect.duration;
					if (effectType.value().shouldApplyEffectTickThisTick(i, effect.amplifier)) {
						effectType.value().applyEffectTick(wrappedPlayer, effect.amplifier);
					}
				}
			}
		}
	}
	

	public static void doTick(Player wrappedPlayer, LivingEntity actualEntity) {
		if (wrappedPlayer instanceof ServerPlayer asServerPlayer) {
			//wrappedPlayer.setHealth(actualEntity.getHealth());
			tickServerPlayer(asServerPlayer);
			//actualEntity.setHealth(wrappedPlayer.getHealth());
		}
		else {
			tickRemoteClientPlayer(wrappedPlayer);
		}
		ServerPlayerLivingWrapper.copyData(actualEntity, wrappedPlayer);
	}

	static void tickServerPlayer(ServerPlayer player) {
		if (!player.isSpectator() || !player.touchingUnloadedChunk()) {
			tickPlayer(player);
		}

//		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
//			ItemStack itemstack = player.getInventory().getItem(i);
//			if (itemstack.getItem().isComplex()) {
//				Packet<?> packet = ((ComplexItem)itemstack.getItem()).getUpdatePacket(itemstack, player.level(), player);
//				if (packet != null) {
//					player.connection.send(packet);
//				}
//			}
//		}
//
//		if (player.getHealth() != player.lastSentHealth
//				|| player.lastSentFood != player.foodData.getFoodLevel()
//				|| player.foodData.getSaturationLevel() == 0.0F != player.lastFoodSaturationZero) {
//			player.connection.send(new ClientboundSetHealthPacket(player.getHealth(), player.foodData.getFoodLevel(), player.foodData.getSaturationLevel()));
//			player.lastSentHealth = player.getHealth();
//			player.lastSentFood = player.foodData.getFoodLevel();
//			player.lastFoodSaturationZero = player.foodData.getSaturationLevel() == 0.0F;
//		}
//
//		if (player.getHealth() + player.getAbsorptionAmount() != player.lastRecordedHealthAndAbsorption) {
//			player.lastRecordedHealthAndAbsorption = player.getHealth() + player.getAbsorptionAmount();
//			player.updateScoreForCriteria(ObjectiveCriteria.HEALTH, Mth.ceil(player.lastRecordedHealthAndAbsorption));
//		}
//
//		if (player.foodData.getFoodLevel() != player.lastRecordedFoodLevel) {
//			player.lastRecordedFoodLevel = player.foodData.getFoodLevel();
//			player.updateScoreForCriteria(ObjectiveCriteria.FOOD, Mth.ceil((float)player.lastRecordedFoodLevel));
//		}
//
//		if (player.getAirSupply() != player.lastRecordedAirLevel) {
//			player.lastRecordedAirLevel = player.getAirSupply();
//			player.updateScoreForCriteria(ObjectiveCriteria.AIR, Mth.ceil((float)player.lastRecordedAirLevel));
//		}
//
//		if (player.getArmorValue() != player.lastRecordedArmor) {
//			player.lastRecordedArmor = player.getArmorValue();
//			player.updateScoreForCriteria(ObjectiveCriteria.ARMOR, Mth.ceil((float)player.lastRecordedArmor));
//		}
//
//		if (player.totalExperience != player.lastRecordedExperience) {
//			player.lastRecordedExperience = player.totalExperience;
//			player.updateScoreForCriteria(ObjectiveCriteria.EXPERIENCE, Mth.ceil((float)player.lastRecordedExperience));
//		}
//
//		if (player.experienceLevel != player.lastRecordedLevel) {
//			player.lastRecordedLevel = player.experienceLevel;
//			player.updateScoreForCriteria(ObjectiveCriteria.LEVEL, Mth.ceil((float)player.lastRecordedLevel));
//		}
//
//		if (player.totalExperience != player.lastSentExp) {
//			player.lastSentExp = player.totalExperience;
//			player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));
//		}

//		if (player.getAbilities().flying && !player.mayFly()) {
//			player.getAbilities().flying = false;
//			player.onUpdateAbilities();
//		}
		
		
//		player.wardenSpawnTracker.tick();
		player.spawnInvulnerableTime--;

//		player.containerMenu.broadcastChanges();
//		if (!player.level().isClientSide && !player.containerMenu.stillValid(player)) {
//			player.closeContainer();
//			player.containerMenu = player.inventoryMenu;
//		}
	}

	static void tickRemoteClientPlayer(Player player) {
//		((AbstractClientPlayer) player).deltaMovementOnPreviousTick = player.getDeltaMovement();
		tickPlayer(player);
		((RemotePlayer) player).calculateEntityAnimation(false);
	}

	static void tickPlayer(Player player) {
		EventHooks.firePlayerTickPre(player);

		if (player.takeXpDelay > 0) {
			player.takeXpDelay--;
		}

//		if (player.isSleeping()) {
//			player.sleepCounter++;
//			if (player.sleepCounter > 100) {
//				player.sleepCounter = 100;
//			}
//
//			if (!player.level().isClientSide && !EventHooks.canEntityContinueSleeping(player, player.level().isDay() ? BedSleepingProblem.NOT_POSSIBLE_NOW : null)) {
//				player.stopSleepInBed(false, true);
//			}
//		} else if (player.sleepCounter > 0) {
//			player.sleepCounter++;
//			if (player.sleepCounter >= 110) {
//				player.sleepCounter = 0;
//			}
//		}

//		player.updateIsUnderwater();
		
		aiStepPlayer(player);
		
		if (!player.level().isClientSide && player.containerMenu != null && !player.containerMenu.stillValid(player)) {
			player.closeContainer();
			player.containerMenu = player.inventoryMenu;
		}

//		player.moveCloak();
		if (!player.level().isClientSide) {
			player.getFoodData().tick(player);
//			if (!player.isSleeping()) {
//				Level level = player.level();
//				// Neo: Advance TIME_SINCE_REST if (a) vanilla daytime handling in effect, or (b) days are shorter, or (c) dayTime has ticked, or (d) dayTime advances are off and we need to ignore day length
//				if (level.getDayTimeFraction() < 0 || level.getDayTimeFraction() >= 1 || player.lastDayTimeTick != level.getDayTime() || !level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).get()) {
//					player.lastDayTimeTick = level.getDayTime();
//					player.awardStat(Stats.TIME_SINCE_REST);
//				}
//			}
		}

//		int i = 29999999;
//		double d0 = Mth.clamp(player.getX(), -2.9999999E7, 2.9999999E7);
//		double d1 = Mth.clamp(player.getZ(), -2.9999999E7, 2.9999999E7);
//		if (d0 != player.getX() || d1 != player.getZ()) {
//			player.setPos(d0, player.getY(), d1);
//		}
//
//		player.attackStrengthTicker++;
//		ItemStack itemstack = player.getMainHandItem();
//		if (!ItemStack.matches(player.lastItemInMainHand, itemstack)) {
//			if (!ItemStack.isSameItem(player.lastItemInMainHand, itemstack)) {
//				player.resetAttackStrengthTicker();
//			}
//
//			player.lastItemInMainHand = itemstack.copy();
//		}
        
		player.getCooldowns().tick();
//		player.updatePlayerPose();
//		if (player.currentImpulseContextResetGraceTime > 0) {
//			player.currentImpulseContextResetGraceTime--;
//		}
		EventHooks.firePlayerTickPost(player);
	}


	
	static void aiStepPlayer(Player player) {
//		if (player.jumpTriggerTime > 0) {
//			player.jumpTriggerTime--;
//		}

		if (player.level().getDifficulty() == Difficulty.PEACEFUL && player.level().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION)) {
			if (player.getHealth() < player.getMaxHealth() && player.tickCount % 20 == 0) {
				player.heal(1.0F);
			}

			FoodData foodData = player.getFoodData();
			if (foodData.getSaturationLevel() < 20.0F && player.tickCount % 20 == 0) {
				foodData.setSaturation(foodData.getSaturationLevel() + 1.0F);
			}

			if (foodData.needsFood() && player.tickCount % 10 == 0) {
				foodData.setFoodLevel(foodData.getFoodLevel() + 1);
			}
		}

		player.getInventory().tick();
		player.oBob = player.bob;


		// LocalPlayer stuff
//		if (this.isControlledCamera()) {
//			this.xxa = this.input.leftImpulse;
//			this.zza = this.input.forwardImpulse;
//			this.jumping = this.input.jumping;
//			this.yBobO = this.yBob;
//			this.xBobO = this.xBob;
//			this.xBob = this.xBob + (this.getXRot() - this.xBob) * 0.5F;
//			this.yBob = this.yBob + (this.getYRot() - this.yBob) * 0.5F;
//		}


		player.setSpeed((float)player.getAttributeValue(Attributes.MOVEMENT_SPEED));
		float f;
		if (player.onGround() && !player.isDeadOrDying() && !player.isSwimming()) {
			f = Math.min(0.1F, (float)player.getDeltaMovement().horizontalDistance());
		} else {
			f = 0.0F;
		}

		player.bob = player.bob + (f - player.bob) * 0.4F;
		if (player.getHealth() > 0.0F && !player.isSpectator()) {
			AABB aabb;
			if (player.isPassenger() && !player.getVehicle().isRemoved()) {
				aabb = player.getBoundingBox().minmax(player.getVehicle().getBoundingBox()).inflate(1.0, 0.0, 1.0);
			} else {
				aabb = player.getBoundingBox().inflate(1.0, 0.5, 1.0);
			}

			List<Entity> entities = player.level().getEntities(player, aabb);
			List<Entity> xpOrbs = Lists.newArrayList();

			for (Entity entity : entities) {
				if (entity.getType() == EntityType.EXPERIENCE_ORB) {
					xpOrbs.add(entity);
				} else if (!entity.isRemoved()) {
					entity.playerTouch(player);
				}
			}

			if (!xpOrbs.isEmpty()) {
				Util.getRandom(xpOrbs, player.getRandom()).playerTouch(player);
			}
		}

//		player.playShoulderEntityAmbientSound(player.getShoulderEntityLeft());
//		player.playShoulderEntityAmbientSound(player.getShoulderEntityRight());
//		if (!player.level().isClientSide && (player.fallDistance > 0.5F || player.isInWater()) || player.getAbilities().flying || player.isSleeping() || player.isInPowderSnow) {
//			player.removeEntitiesOnShoulder();
//		}
	}

}
