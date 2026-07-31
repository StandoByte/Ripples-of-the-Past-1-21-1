package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityLingeringSoundInstance;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.customobjects.DamageSourceModified;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectsClass;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.init.ModStatusEffects;
import com.github.standobyte.jojo.init.power.ModStandAbilities;
import com.github.standobyte.jojo.mechanics.standarrow.StandArrowItem;
import com.github.standobyte.jojo.mechanics.standarrow.StandArrowShardItem;
import com.github.standobyte.jojo.modcompat.ModInteractionUtil;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.effect.StandEffectInstance;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracker;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracking;
import com.github.standobyte.jojo.subsystems.itemtracking.KnownItemState;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.util.constants.LevelEvents;
import com.github.standobyte.jojo.util.functions.DamageUtil;
import com.github.standobyte.jojo.util.functions.NBTUtil;
import com.github.standobyte.jojo.util.functions.StatusEffectUtil;
import com.github.standobyte.jojo.util.objects_java.TickDeltaCounter;

import net.minecraft.Util;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

public class CrazyDLeaveObjectPunchEffect extends StandEffectInstance {
	protected int healTimer = -1;
	protected float healPerTick;
	protected boolean clPlayedSound = false;
	protected SoundSource clSoundSource;
	protected StandInstance clSoundStandSkin;
	protected ItemStack insertedItem = ItemStack.EMPTY;

	public CrazyDLeaveObjectPunchEffect(EntityCustomEffectType<?> effectType) {
		super(effectType);
		isFromStandAction = true;
	}

	@Override
	protected void start() {}
	
	@Override
	public boolean punchTargetPre(EntityActionInstance action, ActionTarget target, DamageSource damageSource) {
		((DamageSourceModified) damageSource).jojo_ripples$setNonLethal();
		return false;
	}

	@Override
	public void punchTargetPost(EntityActionInstance action, ActionTarget target, boolean success, float damageDealt) {
		if (success && target.getEntity() instanceof LivingEntity targetLiving) {
			LivingEntity stand = action.getPerformer();
			if (stand != null) {
				ItemStack item = stand.getMainHandItem();
				if (!item.isEmpty()) {
					if (targetLiving instanceof Skeleton) {
						Level level = targetLiving.level();
						ItemStack itemDrop = item.split(1);
						ItemEntity itemEntity = new ItemEntity(level, targetLiving.getX(), targetLiving.getY(0.75), targetLiving.getZ(), itemDrop);
						level.addFreshEntity(itemEntity);
					}
					else {
						ItemTracker itemTracker = ItemTracking.getItemTracker(item, level);
						this.insertedItem = item.split(1);
						if (itemTracker != null) {
							itemTracker.setAtEntity(insertedItem, targetLiving.getId(), level, 
									KnownItemState.ENTITY_HAS_ITEM, id -> !this.isStopped());
						}

						healTimer = 20;
						healPerTick = damageDealt * 0.5f / healTimer;
						setTargetEntity(targetLiving);
					}
				}
			}
			
		}
		
		if (getTarget() == null) {
			remove();
		}
	}

	@Override
	protected void tick() {
		if (!level.isClientSide()) {
			LivingEntity target = getTargetLiving();
			if (standAction == null || target == null && standAction.isOver()) {
				remove();
				return;
			}
			
			if (healTimer > 0) {
				healTimer--;
				if (target != null && target.isAlive()) {
					if (healPerTick > 0) {
						target.setHealth(target.getHealth() + healPerTick);
						
						MobEffectInstance bleeding = target.getEffect(ModStatusEffects.BLEEDING);
						if (bleeding != null) {
							StatusEffectUtil.reduceEffect(target, ModStatusEffects.BLEEDING, 10, 0);
							if (healTimer % 4 == 0) {
								StatusEffectUtil.reduceEffect(target, ModStatusEffects.BLEEDING, 0, 1);
							}
						}
					}
				}
				else {
					remove();
				}
			}
			else if (healTimer == 0) {
				if (!insertedItem.isEmpty() && target != null && target.isAlive()) {
					target.removeEffect(ModStatusEffects.BLEEDING);
					doTheThing(insertedItem, target, getStandUser());
				}
				
				this.remove();
			}
		}
		else {
			LivingEntity targetEntity = getTargetLiving();
			if (targetEntity != null && targetEntity.isAlive()) {
				if (!clPlayedSound) {
					if (ClientGlobals.canHearStands) {
						if (standAction != null) {
							clSoundSource = standAction.getPerformer().getSoundSource();
							clSoundStandSkin = StandPower.getOptional(standAction.getPowerUser())
									.flatMap(StandPower::getStandInstance)
									.orElse(null);
						}
						
						if (clSoundSource != null && clSoundStandSkin != null) {
							ClientsideSoundsHelper.playNonVanillaClassSound(new EntityLingeringSoundInstance(ClientsideSoundsHelper.withStandSkin(
									ModSoundEvents.CRAZY_DIAMOND_FIX_STARTED.get(), clSoundStandSkin), 
									clSoundSource, 1, 1, targetEntity, level));
							
							ClientsideSoundsHelper.playNonVanillaClassSound(new EntityStoppableSoundInstance(ClientsideSoundsHelper.withStandSkin(
									ModSoundEvents.CRAZY_DIAMOND_FIX_LOOP.get(), clSoundStandSkin), 
									clSoundSource, 1, 1, targetEntity, level.random.nextLong(), 
									() -> this.isStopped()));
						}
						
						clPlayedSound = true;
					}
				}
			}
		}
	}

	@Override
	protected void stop() {
		if (level.isClientSide() && clPlayedSound && clSoundSource != null && clSoundStandSkin != null) {
			LivingEntity targetEntity = getTargetLiving();
			if (targetEntity != null && targetEntity.isAlive()) {
				ClientsideSoundsHelper.playNonVanillaClassSound(new EntityLingeringSoundInstance(ClientsideSoundsHelper.withStandSkin(
						ModSoundEvents.CRAZY_DIAMOND_FIX_ENDED.get(), clSoundStandSkin), 
						clSoundSource, 1, 1, targetEntity, level));
			}
		}
	}


	private TickDeltaCounter clientParticlesArm = new TickDeltaCounter();
	@Override
	public void onFrame(float tickDelta) {
		if (ClientGlobals.canSeeStands && CrazyDMishealingPunchEffect.isDoingPunchWithEffect(this)) {
			CrazyDMishealingPunchEffect.addParticlesOnFist(this, tickDelta, clientParticlesArm, HumanoidArm.RIGHT);
		}
	}
	

	@Override
	protected void writeAdditionalSaveData(CompoundTag nbt, HolderLookup.Provider registries) {
		super.writeAdditionalSaveData(nbt);
		nbt.putInt("HealTimer", healTimer);
		nbt.putFloat("HealPerTick", healPerTick);
		if (!insertedItem.isEmpty()) {
			nbt.put("Item", insertedItem.save(registries));
		} 
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag nbt, HolderLookup.Provider registries) {
		super.readAdditionalSaveData(nbt);
		healTimer = nbt.getInt("HealTimer");
		healPerTick = nbt.getFloat("HealPerTick");
		insertedItem = NBTUtil.getCompoundOptional(nbt, "Item").map(
				itemNbt -> ItemStack.parseOptional(registries, itemNbt))
				.orElse(ItemStack.EMPTY);
	}



	public static final Map<Item, FoodProperties> ALSO_HAVE_NUTRITION = Util.make(new HashMap<>(), map -> {
		map.put(Items.CAKE, new FoodProperties(12, 2.4f, false, 0, Optional.empty(), Collections.emptyList()));
		map.put(Items.HONEY_BLOCK, new FoodProperties(24, 4.8f, false, 0, Optional.empty(), Collections.emptyList()));
	});
	public static final Set<Item> CAN_BE_DIGESTED = Util.make(new HashSet<>(), set -> {
		Collections.addAll(set, Items.SNOWBALL, Items.SNOW, Items.SNOW_BLOCK, Items.ICE, Items.PACKED_ICE, Items.BLUE_ICE);
	});
	public static final Set<Item> CAN_NOT_BE_DIGESTED = Util.make(new HashSet<>(), set -> {
		Collections.addAll(set, Items.HONEY_BOTTLE);
	});
	public void doTheThing(ItemStack itemStack, LivingEntity target, LivingEntity user) {
		Item item = itemStack.getItem();
		Level level = target.level();

		FoodProperties foodProperties = itemStack.getFoodProperties(target);
		if (foodProperties == null) {
			foodProperties = ALSO_HAVE_NUTRITION.get(item);
		}
		
		if (foodProperties != null) {
			target.eat(level, itemStack.copy(), foodProperties);
		}
		
		boolean digestible = (foodProperties != null || CAN_BE_DIGESTED.contains(item)) && !CAN_NOT_BE_DIGESTED.contains(item);
		if (!digestible) {
			CrazyDLeftIndigestibleObjectEffect insertNonDigestibleItem = ModStandAbilities.
					EFFECT_CD_INDIGESTIBLE_ITEM_INSIDE_TARGET.get().create(level);
			EntityCustomEffectsClass.getCustomNonStandEffects(target, true).addEffect(insertNonDigestibleItem);
			insertNonDigestibleItem.setItem(insertedItem);
		}
		
		PotionContents potion = itemStack.get(DataComponents.POTION_CONTENTS);
		if (potion != null) {
			float durationMultiplier = item == Items.TIPPED_ARROW ? 0.125f : 1;
			for (MobEffectInstance effectInstance : potion.potion().get().value().getEffects()) {
				target.addEffect(
						new MobEffectInstance(
								effectInstance.getEffect(),
								Math.max(effectInstance.mapDuration(duration -> (int) (duration * durationMultiplier)), 1),
								effectInstance.getAmplifier(),
								effectInstance.isAmbient(),
								effectInstance.isVisible()),
						entity);
			}
		}

		if (item == Items.CHORUS_FRUIT) 					chorusFruitTeleport(target, user);
		else if (item == Items.ENDER_EYE)					enderEyeFlight(target, itemStack, user);
		else if (item == Items.FIREWORK_ROCKET)				fireworkFlight(target, itemStack, user);
		else if (item == Items.SNOWBALL)					target.setTicksFrozen(80);
		else if (item == Items.SNOW)						target.setTicksFrozen(160);
		else if (item == Items.SNOW_BLOCK
				|| item == Items.POWDER_SNOW_BUCKET)		target.setTicksFrozen(240);
		else if (item == Items.ICE)							target.setTicksFrozen(400);
		else if (item == Items.PACKED_ICE)					target.setTicksFrozen(600);
		else if (item == Items.BLUE_ICE)					target.setTicksFrozen(800);
		else if (item == Items.FIRE_CHARGE)					DamageUtil.setOnFire(target, 100, false);
		else if (item == Items.BLAZE_POWDER)				DamageUtil.setOnFire(target, 200, false);
		else if (item == Items.BLAZE_ROD)					DamageUtil.setOnFire(target, 400, false);
		else if (item == Items.LAVA_BUCKET)					DamageUtil.setOnFire(target, 400, false);
		else if (item == Items.GLOWSTONE_DUST
				|| item == Items.GLOW_INK_SAC)				target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100));
		else if (item == Items.SPECTRAL_ARROW)				target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
		else if (item == Items.GLOWSTONE)					target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400));
		else if (item == Items.EXPERIENCE_BOTTLE)			giveXp(target);
		else if (item == Items.MILK_BUCKET)					target.removeEffectsCuredBy(EffectCures.MILK);
		else if (item == Items.HONEY_BOTTLE 
				|| item == Items.HONEY_BLOCK)				target.removeEffectsCuredBy(EffectCures.HONEY);
//		else if (item == Items.ENCHANTED_GOLDEN_APPLE)		VampirismUtil.onEnchantedGoldenAppleEaten(target);
		else if (item instanceof StandArrowItem 
				|| item instanceof StandArrowShardItem)		StandArrowItem.giveStand(level, target);
	}

	private static void chorusFruitTeleport(LivingEntity target, LivingEntity user) {
		if (ModInteractionUtil.isEntityEnderman(target)) {
			target.heal(6);
			return;
		}
		double xPrev = target.getX();
		double yPrev = target.getY();
		double zPrev = target.getZ();

		Level level = target.level();
		for(int tpTry = 0; tpTry < 16; ++tpTry) {
			RandomSource random = target.getRandom();
			//double x = entity.getX() + (random.nextDouble() - 0.5D) * 16.0D;
			//double y = Mth.clamp(entity.getY() + (double)(random.nextInt(16) - 8), 0.0D, (double)(entity.level.getHeight() - 1));
			//double z = entity.getZ() + (random.nextDouble() - 0.5D) * 16.0D;
			double x;
			double y = Mth.clamp(target.getY() + (double)(random.nextInt(16) - 8), 0.0D, (double)(level.getHeight() - 1));
			double z;
			if (user != null) {
				Vec3 middlePos = target.position().add(user.getLookAngle().scale(12));
				x = middlePos.x + (random.nextDouble() - 0.5) * 8.0;
				z = middlePos.z + (random.nextDouble() - 0.5) * 8.0;
			}
			else {
				x = xPrev + (random.nextDouble() + 1.0) * (random.nextBoolean() ? 1 : -1) * 8.0;
				z = zPrev + (random.nextDouble() + 1.0) * (random.nextBoolean() ? 1 : -1) * 8.0;
			}
			if (target.isPassenger()) {
				target.stopRiding();
			}

			EntityTeleportEvent.ChorusFruit event = EventHooks.onChorusFruitTeleport(target, x, y, z);
			if (!event.isCanceled() && target.randomTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ(), true)) {
				SoundEvent soundevent = target instanceof Fox ? SoundEvents.FOX_TELEPORT : SoundEvents.CHORUS_FRUIT_TELEPORT;
				target.setYRot(random.nextFloat() * 360F);
				target.yRotO = target.getYRot();
				level.playSound((Player)null, xPrev, yPrev, zPrev, soundevent, SoundSource.PLAYERS, 1.0F, 1.0F);
				target.playSound(soundevent, 1.0F, 1.0F);
				break;
			}
		}
	}

	private static void giveXp(LivingEntity entity) {
		Level level = entity.level();
		level.levelEvent(LevelEvents.PARTICLES_SPLASH_POTION, entity.blockPosition().above(), PotionContents.getColor(Potions.WATER));
		int xp = 3 + level.random.nextInt(5) + level.random.nextInt(5);
		if (entity instanceof Player player) {
			Optional<EnchantedItemInUse> entry = EnchantmentHelper.getRandomItemWith(EnchantmentEffectComponents.REPAIR_WITH_XP, player, ItemStack::isDamaged);
			if (entry.isPresent()) {
				ItemStack itemstack = entry.get().itemStack();
				if (!itemstack.isEmpty() && itemstack.isDamaged()) {
					int i = Math.min((int)(xp * itemstack.getXpRepairRatio()), itemstack.getDamageValue());
					xp -= i / 2;
					itemstack.setDamageValue(itemstack.getDamageValue() - i);
				}
			}

			if (xp > 0) {
				player.giveExperiencePoints(xp);
			}
		}
		else {
			while (xp > 0) {
				int xpThisOrb = ExperienceOrb.getExperienceValue(xp);
				xp -= xpThisOrb;
				level.addFreshEntity(new ExperienceOrb(level, entity.getX(), entity.getY(), entity.getZ(), xpThisOrb));
			}
		}
	}

	private static void enderEyeFlight(LivingEntity entity, ItemStack item, LivingEntity user) {
//		Level level = entity.level();
//		if (!level.isClientSide()) {
//			ServerLevel world = (ServerLevel) level;
//			BlockPos strongholdPos = world.findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED, entity.blockPosition(), 100, false);
//			if (strongholdPos != null) {
//				EyeOfEnder eyeOfEnder = new EyeOfEnderInsideEntity(level, entity);
//
//				eyeOfEnder.setItem(item);
//				eyeOfEnder.signalTo(strongholdPos);
//
//				world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDER_EYE_LAUNCH, 
//						SoundSource.NEUTRAL, 0.5F, 0.4F / (entity.getRandom().nextFloat() * 0.4F + 0.8F));
//				world.levelEvent(null, 1003, entity.blockPosition(), 0);
//
//				world.addFreshEntity(eyeOfEnder);
//
//				if (entity instanceof ServerPlayer player) {
//					CriteriaTriggers.USED_ENDER_EYE.trigger(player, strongholdPos);
//				}
//				if (user instanceof ServerPlayer player) {
//					CriteriaTriggers.USED_ENDER_EYE.trigger(player, strongholdPos);
//				}
//			}
//		}
	}

	private static void fireworkFlight(LivingEntity entity, ItemStack item, LivingEntity user) {
//		Level level = entity.level();
//		FireworkRocketEntity firework = new FireworkInsideEntity(level, item, entity);
//		level.addFreshEntity(firework);
	}

}
