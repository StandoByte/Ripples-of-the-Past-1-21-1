package com.github.standobyte.jojoimpl.stands.crazydiamond;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.entityrender.ModelUtil;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityLingeringSoundInstance;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.client.util.functions.ClientUtil;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.entityattachment.syncheddata.SyncedDataHolderExtended;
import com.github.standobyte.jojo.init.ModEntityDataSerializers;
import com.github.standobyte.jojo.init.ModParticles;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.init.ModStatusEffects;
import com.github.standobyte.jojo.powersystem.entityaction.ActionPhase;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil;
import com.github.standobyte.jojo.powersystem.standpower.effect.StandEffectInstance;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.subsystems.target.AimingEntity;
import com.github.standobyte.jojo.subsystems.target.TargetHitPart;
import com.github.standobyte.jojo.util.functions.MathUtil;
import com.github.standobyte.jojo.util.functions.NBTUtil;
import com.github.standobyte.jojo.util.functions.StatusEffectUtil;
import com.github.standobyte.jojo.util.objects_java.TickDeltaCounter;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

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
	public void punchTargetPost(EntityActionInstance action, ActionTarget target, boolean success, float damageDealt) {
		if (success && target.getEntity() instanceof LivingEntity targetLiving) {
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
				if (target != null && target.isAlive()) {
					target.removeEffect(ModStatusEffects.BLEEDING);
					TargetHitPart hitPart = synchedData.get(HIT_BODY_PART);
					switch (hitPart) {
						case HEAD -> {
							StatusEffectUtil.give(target, ModStatusEffects.MISHEALED_FACE, 200, 0);
						}
						case TORSO_ARMS -> {
							StatusEffectUtil.give(target, ModStatusEffects.MISHEALED_ARMS, 200, 0);							
						}
						case LEGS -> {
							StatusEffectUtil.give(target, ModStatusEffects.MISHEALED_LEGS, 200, 0);
						}
					}
				}
				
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


	protected TickDeltaCounter clientParticlesTarget = new TickDeltaCounter();
	protected TickDeltaCounter clientParticlesArm = new TickDeltaCounter();
	@Override
	public void onFrame(float tickDelta) {
		if (ClientGlobals.canSeeStands) {
			// particles on the target
			TargetHitPart targetHitPart = synchedData.get(HIT_BODY_PART);
			if (targetHitPart != null) {
				LivingEntity targetEntity = getTargetLiving();
				if (targetEntity != null) {
					double y0;
					double y1;
					switch (targetHitPart) {
						case HEAD -> {
							y0 = 0.75;
							y1 = 1;
						}
						case LEGS -> {
							y0 = 0;
							y1 = 0.375;
						}
						case TORSO_ARMS -> {
							y0 = 0.375;
							y1 = 0.75;
						}
						default -> throw new AssertionError();
					}
					
					addParticlesOnLivingHeight(this, targetEntity, tickDelta, clientParticlesTarget, y0, y1);
				}
			}

			// particles on Crazy Diamond's fist
			if (isDoingPunchWithEffect(this)) {
				addParticlesOnFist(this, tickDelta, clientParticlesArm, HumanoidArm.LEFT);
			}
		}
	}
	
	public static boolean isDoingPunchWithEffect(StandEffectInstance effect) {
		return effect.standAction != null && !effect.standAction.isOver() && effect.standAction.getPhase() != ActionPhase.RECOVERY;
	}
	
	public static void addParticlesOnFist(StandEffectInstance effect, float tickDelta, TickDeltaCounter counter, HumanoidArm punchingArm) {
		StandEntity standEntity = StandUtil.getSummonedStand(effect.getUserPower());
		if (standEntity != null) {
			double scaleX = 0.25;
			double scaleY = 0.375;
			double scaleZ = 0.25;
			// scaleX += 0.05; scaleY += 0.05; scaleZ += 0.05;
			Vec3 initialOffset = new Vec3(0, -0.1875, 0);
			int particleCount = counter.add(tickDelta, 2f);
			for (int i = 0; i < particleCount; i++) {
				Vec3 offset = initialOffset;
				RandomSource random = standEntity.getRandom();
				offset = offset.add(
						(random.nextDouble() - 0.5) * scaleX,
						(random.nextDouble() - 0.5) * scaleY,
						(random.nextDouble() - 0.5) * scaleZ);
				
				Vec3 handPos = ModelUtil.getModelPartPos(standEntity, 
						punchingArm == HumanoidArm.RIGHT ? "right_arm_bend" : "left_arm_bend", 
						offset);
				if (handPos == null) break;
				
				handPos = handPos.yRot(-standEntity.yBodyRot * MathUtil.DEG_TO_RAD);
				handPos = standEntity.position().add(handPos);
				
				effect.level.addParticle(ModParticles.CD_RESTORATION.get(), 
						handPos.x, 
						handPos.y, 
						handPos.z, 
						0, 0, 0);
			}
		}
	}
	
	public static void addParticlesOnLivingHeight(StandEffectInstance effect, Entity entity, float tickDelta, TickDeltaCounter counter, double y0Ratio, double y1Ratio) {
		double entityWidth = entity.getBbWidth();
		double entityHeight = entity.getBbHeight();

		double y0 = entityHeight * y0Ratio;
		double y1 = entityHeight * y1Ratio;
		double height = y1 - y0;
		int particleCount = counter.add(tickDelta, 
				(float) (entityWidth * entityWidth * height) * 4);
		RandomSource random = entity.getRandom();
		Vec3 position = entity.getPosition(ClientUtil.partialTick(entity));
		for (int i = 0; i < particleCount; i++) {
			effect.level.addParticle(ModParticles.CD_RESTORATION.get(), 
					position.x + entityWidth * (2 * random.nextDouble() - 1), 
					position.y + y0 + random.nextDouble() * height, 
					position.z + entityWidth * (2 * random.nextDouble() - 1), 
					0, 0, 0);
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
