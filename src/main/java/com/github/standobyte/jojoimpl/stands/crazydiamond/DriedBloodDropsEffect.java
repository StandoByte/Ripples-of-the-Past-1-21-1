package com.github.standobyte.jojoimpl.stands.crazydiamond;

import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.entityattachment.syncheddata.DataParameter;
import com.github.standobyte.jojo.entityattachment.syncheddata.SyncedDataHolderExtended;
import com.github.standobyte.jojo.init.power.ModStandAbilities;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.effect.StandEffectInstance;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class DriedBloodDropsEffect extends StandEffectInstance implements SyncedDataHolderExtended {
	public static final int MAX_USAGES = 3;
	public static final int DURATION = 6000;
	public static final int DECREMENT_INTERVAL = DURATION / MAX_USAGES;
	public static final DataParameter<Integer> USAGES = DataParameter.defineId(
			DriedBloodDropsEffect.class, EntityDataSerializers.INT, MAX_USAGES);
	private int disappearTicks = 0;

	public DriedBloodDropsEffect(EntityCustomEffectType<?> effectType) {
		super(effectType);
		needsTarget = true;
		removeOnUserLogout = false;
	}

	@Override
	public void defineSynchedData(Builder builder) {
		USAGES.define(builder);
	}

	@Override
	public <T> void onSyncedDataUpdated(T oldValue, T newValue, EntityDataAccessor<T> dataAccessor) {
		if (dataAccessor == USAGES.param) {
			if (!level.isClientSide() && ((int) newValue) <= 0) {
				remove();
			}
		}
	}

	@Override
	protected void start() {}

	@Override
	protected void tick() {
		if (!level.isClientSide()) {
			Entity target = getTarget();
			int prevDisappearTicks = disappearTicks;
			if (target != null) {
				++disappearTicks;
				if (target.isInWaterOrBubble()) {
					disappearTicks += 29;
				}
				else if (target.isInWaterOrRain()) {
					++disappearTicks;
				}
			}
			if (disappearTicks >= DURATION) {
				remove();
			}
			else {
				int timeSegmentPrev = prevDisappearTicks / DECREMENT_INTERVAL;
				int timeSegmentNew = disappearTicks / DECREMENT_INTERVAL;
				if (timeSegmentNew > timeSegmentPrev) {
					setUsages(getUsages() - (timeSegmentNew - timeSegmentPrev));
				}
			}
		}
	}

	public void resetTicks() {
		disappearTicks = 0;
	}

	public int getUsages() {
		return USAGES.get(synchedData);
	}

	public void setUsages(int usages) {
		USAGES.set(synchedData, usages);
	}

	public boolean consumeUsage() {
		if (!isStopped()) {
			int usages = getUsages();
			if (usages > 0) {
				setUsages(usages - 1);
				return true;
			}
		}
		
		return false;
	}

	@Override
	protected void stop() {}

	@Override
	protected void writeAdditionalSaveData(CompoundTag nbt) {
		super.writeAdditionalSaveData(nbt);
		nbt.putInt("BloodTicks", disappearTicks);
		nbt.putInt("Usages", getUsages());
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag nbt) {
		super.readAdditionalSaveData(nbt);
		disappearTicks = nbt.getInt("BloodTicks");
		setUsages(nbt.getInt("Usages"));
	}
	
	
	public static boolean onPossibleBloodSplash(boolean confirmedSplash, LivingEntity bleedingEntity, LivingEntity targetEntity, float bleedAmount) {
		if (confirmedSplash || bleedingEntity != null && targetEntity.getRandom().nextFloat() < bleedAmount / 5) {
			StandPower power = StandPower.get(bleedingEntity);
			if (power != null && power.hasPower()
					&& power.isAbilityUnlocked("blood_cutter")
					&& CrazyDBloodCutterEntity.canHaveBloodDropsOn(targetEntity, power)) {
				/*DriedBloodDropsEffect bloodDrops = */ power.userStandEffects.getOrCreateEffect(ModStandAbilities.EFFECT_CD_BLOOD_DROPS.get(), targetEntity);
				return true;
			}
		}

		return false;
	}

}
