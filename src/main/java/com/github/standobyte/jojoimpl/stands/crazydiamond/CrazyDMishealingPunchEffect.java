package com.github.standobyte.jojoimpl.stands.crazydiamond;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityLingeringSoundInstance;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.entityattachment.syncheddata.SyncedDataHolderExtended;
import com.github.standobyte.jojo.init.ModEntityDataSerializers;
import com.github.standobyte.jojo.init.ModParticles;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.effect.StandEffectInstance;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.subsystems.target.AimingEntity;
import com.github.standobyte.jojo.subsystems.target.TargetHitPart;
import com.github.standobyte.jojo.util.functions.NBTUtil;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class CrazyDMishealingPunchEffect extends StandEffectInstance implements SyncedDataHolderExtended {
	public static final EntityDataAccessor<TargetHitPart> HIT_BODY_PART = SynchedEntityData.defineId(
			CrazyDMishealingPunchEffect.class, ModEntityDataSerializers.HIT_BODY_PART.get());
	
	protected int healTimer = -1;
	protected float healPerTick;
	protected boolean clPlayedSound = false;
	protected SoundSource clSoundSource;
	protected StandInstance clSoundStandSkin;

	public CrazyDMishealingPunchEffect(EntityCustomEffectType<?> effectType) {
		super(effectType);
		isFromStandAction = true;
	}

	@Override
	public void defineSynchedData(Builder builder) {
		builder.define(HIT_BODY_PART, TargetHitPart.HEAD);
	}

	@Override
	public <T> void onSyncedDataUpdated(T oldValue, T newValue, EntityDataAccessor<T> dataAccessor) {}
	
	@Override
	protected void start() {}
	
	@Override
	public void punchTargetPost(EntityActionInstance action, ActionTarget target, float damageDealt) {
		if (target.getEntity() instanceof LivingEntity targetLiving) {
			Entity aimingEntity = action.getAimingEntity(AimingEntity.CAMERA_ENTITY);
			TargetHitPart targetBodyPart = TargetHitPart.getHitPart(aimingEntity, targetLiving);
			if (targetBodyPart != null) {
				synchedData.set(HIT_BODY_PART, targetBodyPart);
				setTargetEntity(targetLiving);
				healTimer = 20;
				healPerTick = damageDealt * 0.5f / healTimer;
				return;
			}
		}
		
		remove();
	}

	@Override
	protected void tick() {
		if (!level.isClientSide()) {
			if (standAction == null || standAction.isOver() && getTargetLiving() == null) {
				remove();
				return;
			}
			
			if (healTimer > 0) {
				healTimer--;
				LivingEntity target = getTargetLiving();
				if (target != null && target.isAlive()) {
					if (healPerTick > 0) {
						target.setHealth(target.getHealth() + healPerTick);
					}
				}
				else {
					remove();
				}
			}
			else if (healTimer == 0) {
				TargetHitPart hitPart = synchedData.get(HIT_BODY_PART);
				// TODO give mishealed status effect
				
				remove();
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
				
				if (ClientGlobals.canSeeStands) {
					TargetHitPart hitPart = synchedData.get(HIT_BODY_PART);
					if (hitPart != null) {
						double y0;
						double y1;
						double entityHeight = targetEntity.getBbHeight();
						switch (hitPart) {
							case HEAD -> {
								y0 = entityHeight * 0.75;
								y1 = entityHeight;
							}
							case LEGS -> {
								y0 = 0;
								y1 = entityHeight * 0.375;
							}
							case TORSO_ARMS -> {
								y0 = entityHeight * 0.375;
								y1 = entityHeight * 0.75;
							}
							default -> throw new AssertionError();
						}
						
						double height = y1 - y0;
						int particlesCount = Math.max(Mth.ceil(targetEntity.getBbWidth() * targetEntity.getBbWidth() * height), 1);
						RandomSource random = targetEntity.getRandom();
						for (int i = 0; i < particlesCount; i++) {
							level.addParticle(ModParticles.CD_RESTORATION.get(), 
									targetEntity.getRandomX(1), 
									targetEntity.getY() + y0 + random.nextDouble() * height, 
									targetEntity.getRandomZ(1), 
									0, 0, 0);
						}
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


	@Override
	protected void writeAdditionalSaveData(CompoundTag nbt) {
		super.writeAdditionalSaveData(nbt);
		TargetHitPart hitPart = synchedData.get(HIT_BODY_PART);
		if (hitPart != null) NBTUtil.putEnum(nbt, "HitPart", hitPart);
		nbt.putInt("HealTimer", healTimer);
		nbt.putFloat("HealPerTick", healPerTick);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag nbt) {
		super.readAdditionalSaveData(nbt);
		TargetHitPart hitPart = NBTUtil.getEnum(nbt, "HitPart", TargetHitPart.class);
		if (hitPart != null) synchedData.set(HIT_BODY_PART, hitPart);
		healTimer = nbt.getInt("HealTimer");
		healPerTick = nbt.getFloat("HealPerTick");
	}

}
