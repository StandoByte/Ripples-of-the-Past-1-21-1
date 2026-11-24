package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.Optional;

import org.spongepowered.include.com.google.common.base.Objects;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.ClientProxy;
import com.github.standobyte.jojo.client.entityanim.LivingAnimState;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityLingeringSoundInstance;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.entityattachment.syncheddata.DataParameter;
import com.github.standobyte.jojo.entityattachment.syncheddata.SyncedDataHolderExtended;
import com.github.standobyte.jojo.init.ModEntityDataSerializers;
import com.github.standobyte.jojo.init.ModParticles;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.init.ModStatusEffects;
import com.github.standobyte.jojo.mechanics.resolve.ResolveModeEffect;
import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.AbilityType;
import com.github.standobyte.jojo.powersystem.ability.condition.ConditionCheck;
import com.github.standobyte.jojo.powersystem.entityaction.ActionPhase;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.entityaction.LivingComponentAction;
import com.github.standobyte.jojo.powersystem.entityaction.type.EntityActionType;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil.StandAndUserEntity;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntityAbility;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandOffsetFromUser;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.subsystems.target.ActionTarget.TargetType;
import com.github.standobyte.jojo.subsystems.target.AimingEntity;
import com.github.standobyte.jojo.util.functions.JojoModUtil;
import com.github.standobyte.jojo.util.functions.MathUtil;
import com.github.standobyte.jojo.util.functions.StatusEffectUtil;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityBarrageAbility;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityBarrageAbility.BarrageVisuals;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityBarrageAbility.BarrageVisualsAnimTimer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CrazyDHealAbility extends StandEntityAbility {
	public float healSpeed;

	public CrazyDHealAbility(AbilityType<?> abilityType, AbilityId abilityId) {
		super(abilityType, abilityId, HealingAction::new);
		setButtonHoldPhase(ActionPhase.PERFORM);
		setDefaultPhaseLength(ActionPhase.RECOVERY, StandEntityBarrageAbility.RECOVERY_LENGTH);
		healSpeed = 1;
		// TODO ! (CD heal) friendly fire
		// TODO ! (CD heal) aim at dying entities
//		friendlyFire = true;
	}
	
	// TODO ! (CD heal) gray out the ability if you're not aiming at a correct target

	public static class HealingAction extends EntityActionInstance implements SyncedDataHolderExtended {
		public BleedingTimer bleedingTimer;
		protected ActionTarget srvHealingTarget;
		protected boolean srvHealingTargetBarraging = false;
		protected BarrageVisualsAnimTimer clBarrageVisualsTimer = new BarrageVisualsAnimTimer();

		public HealingAction(EntityActionType ability) {
			super(ability);
		}
		
		@Override
		public void onButtonStopHold() {
			startRecovery();
		}
		
		// TODO !! (CD heal) pose only when it has a target (start counting animation ticks from there)
		
		@Override
		public boolean canBeCancelledInto(EntityActionType cancellingAbility) {
			return true;
		}
		

		@Override
		public void actionTick() {
			Level level = level();
			StandEntity standEntity = performer instanceof StandEntity s ? s : null;
			if (phase == ActionPhase.PERFORM) {
				HealResult.Synched curHealing;
				if (!level.isClientSide()) {
					ActionTarget aimTarget = LivingComponentAction.getAim(performer).getTarget();
					HealResult healResult = restoreTarget(aimTarget, standEntity);
					curHealing = healResult.synched;
					if (healResult.hpForExp > 0) {
						StandPower userPower = standEntity.getUserPower();
						if (userPower != null) {
							userPower.addExp(healResult.hpForExp * 0.1f);
						}
					}
					synchedData.set(HEAL_RESULT, curHealing);
					
					BarrageVisuals barrageVisuals;
					if (healResult.barrageVisuals) {
						Vec3 targetPos = curHealing.restoringHealth && !aimTarget.isEmpty(level) ? aimTarget.getCenterPos() : null;
						barrageVisuals = new BarrageVisuals(true, Optional.ofNullable(targetPos));
					}
					else {
						barrageVisuals = BarrageVisuals.NOT_BARRAGING;
					}
					BARRAGE_VISUALS.set(synchedData, barrageVisuals);
				}
				
				else {
					curHealing = synchedData.get(HEAL_RESULT);
					if (curHealing.restoringHealth && curHealing.target.getType() == TargetType.ENTITY) {
						Entity targetEntity = curHealing.target.getEntity();
						if (targetEntity != null) {
							if (targetEntity instanceof LivingEntity targetLiving) {
								StandAndUserEntity standAndUser = StandUtil.getStandAndUser(targetLiving);
								
								if (standAndUser.standUser != null) 
									addParticlesAround(standAndUser.standUser);
								if (standAndUser.standEntity != null) 
									addParticlesAround(standAndUser.standEntity);
								
								if (curHealing.deathTime != HealResult.Synched.NO_DEATH_TIME_CHANGE) {
									if (standAndUser.standUser != null) standAndUser.standUser.deathTime = curHealing.deathTime;
									if (standAndUser.standEntity != null) standAndUser.standEntity.deathTime = curHealing.deathTime;
								}
							}
							else {
								addParticlesAround(targetEntity);
							}
						}
					}
				}
				
				userWalkSpeed = curHealing.restoringHealth ? 0.6f : 1;
			}
			
			if (level.isClientSide() && standEntity != null) {
				BarrageVisuals barrageVisuals = BARRAGE_VISUALS.get(synchedData);
				barrageVisuals.clientTick(standEntity, clBarrageVisualsTimer);
			}
		}
		
		@Override
		public void onSetPhase(ActionPhase newPhase) {
			if (newPhase == ActionPhase.RECOVERY) {
				userWalkSpeed = 1;
				if (performer instanceof StandEntity stand) {
					stand.offsetFromUser.resetToIdle();
				}
				synchedData.set(HEAL_RESULT, new HealResult.Synched());
				BARRAGE_VISUALS.set(synchedData, BarrageVisuals.NOT_BARRAGING);
			}
		}
		
		public void onHealResultUpdated(HealResult.Synched old, HealResult.Synched cur) {
			Level level = level();
			cur.target.resolveEntityId(level);
			
			if (old == null) {
				old = new HealResult.Synched();
			}
			
			if (cur.restoringHealth != old.restoringHealth) {
				StandEntity standEntity = performer instanceof StandEntity __ ? __ : null;
				if (level.isClientSide() && standEntity != null && ClientGlobals.canHearStands) {
					if (cur.restoringHealth) {
						Entity targetEntity = cur.target.getEntity();
						if (targetEntity != null) {
							ClientsideSoundsHelper.playNonVanillaClassSound(new EntityLingeringSoundInstance(ClientsideSoundsHelper.withStandSkin(
									ModSoundEvents.CRAZY_DIAMOND_FIX_STARTED.get(), standEntity), 
									standEntity.getSoundSource(), 1, 1, targetEntity, level));
							
							ClientsideSoundsHelper.playNonVanillaClassSound(new EntityStoppableSoundInstance(ClientsideSoundsHelper.withStandSkin(
									ModSoundEvents.CRAZY_DIAMOND_FIX_LOOP.get(), standEntity), 
									standEntity.getSoundSource(), 1, 1, targetEntity, level.random.nextLong(), 
									() -> this.isOver() || this.phase != ActionPhase.PERFORM || !this.synchedData.get(HEAL_RESULT).restoringHealth));
						}
					}
					else {
						Entity targetEntity = old != null ? old.target.getEntity() : null;
						if (targetEntity != null) {
							ClientsideSoundsHelper.playNonVanillaClassSound(new EntityLingeringSoundInstance(ClientsideSoundsHelper.withStandSkin(
									ModSoundEvents.CRAZY_DIAMOND_FIX_ENDED.get(), standEntity), 
									standEntity.getSoundSource(), 1, 1, targetEntity, level));
						}
					}
				}
			}
			
			if (cur.stayAtTarget != old.stayAtTarget) {
				StandEntity standEntity = performer instanceof StandEntity __ ? __ : null;
				if (standEntity != null) {
					if (cur.stayAtTarget) {
						_setStandOffset(standEntity, new Vec3(0, standEntity.Y_OFFSET, 1.5), 
								StandOffsetFromUser.Rotations.HEAD_XY, false);
					}
					else {
						standEntity.offsetFromUser.resetToIdle();
					}
				}
			}

			if (!cur.target.equals(old.target)) {
				if (cur.target.getType() == TargetType.ENTITY) {
					standRotationTarget = cur.target;
					aimAs = AimingEntity.STAND;
					
					Entity targetEntity = cur.target.getEntity();
					LivingEntity user = getPowerUser();
					if (user == targetEntity && user != null && user.level().isClientSide() && user == ClientProxy.getClientPlayer()) {
						ClientProxy.setOverlayMessage(ConditionCheck.message("cd_heal_self"), false);
					}
				}
				else {
					standRotationTarget = ActionTarget.EMPTY;
					aimAs = AimingEntity.CAMERA_ENTITY;
				}
			}
			
			if (cur.isTargetFullyHealed && level.isClientSide()) {
				ClientProxy.setOverlayMessage(Component.translatable(
						old.restoringHealth ? "jojo.message.cd_heal_fixed_full" : "jojo.message.cd_heal_already_full"), false);
			}
		}

		public HealResult restoreTarget(ActionTarget target, StandEntity crazyDiamond) {
			if (crazyDiamond.level().isClientSide()) return null;
			
			HealResult result = new HealResult();
			result.synched.target = target;
			LivingEntity user = getPowerUser();
			result.barrageVisuals |= user != null && ResolveModeEffect.getResolveEffectLvl(user) >= 0;
			
			Entity targetEntity = target.getEntity();
			if (target.getType() == TargetType.ENTITY && targetEntity != null) {
				Level level = targetEntity.level();
				
				if (targetEntity != performer && targetEntity != user) {
					if (targetEntity instanceof LivingEntity targetLiving) {
						healLivingEntity(level, targetLiving, crazyDiamond, result);
					}
					
					else if (targetEntity instanceof ModEntityWithHealth toHeal) {
						if (toHeal.getHealth() < toHeal.getMaxHealth()) {
							float hpToHeal = toHeal.getMaxHealth() / 40 * (float) healSpeedWithConfig(crazyDiamond);
							toHeal.setHealth(toHeal.getHealth() + hpToHeal);
							result.hpForExp = hpToHeal;
							
							result.synched.restoringHealth = true;
						}
						else {
							result.synched.isTargetFullyHealed = true;
						}
					}
					
					else if (targetEntity instanceof Boat toHeal) {
						if (toHeal.getDamage() > 0) {
							if (!level.isClientSide()) {
								float hpToHeal = (float) healSpeedWithConfig(crazyDiamond);
								toHeal.setDamage(Math.max(toHeal.getDamage() - hpToHeal, 0));
								result.hpForExp = hpToHeal;
							}
							result.synched.restoringHealth = true;
						}
						else {
							result.synched.isTargetFullyHealed = true;
						}
					}
				}
			}
			
			if (result.synched.restoringHealth) {
				if (srvHealingTarget == null || !srvHealingTarget.sameTarget(target)) {
					srvHealingTarget = target;
					srvHealingTargetBarraging = result.barrageVisuals;
				}
				else {
					result.barrageVisuals |= srvHealingTargetBarraging;
				}
				result.synched.stayAtTarget = true;
			}
			else if (targetEntity != null && targetEntity.isAlive() 
					&& srvHealingTarget != null && srvHealingTarget.sameTarget(target)) {
				result.barrageVisuals |= srvHealingTargetBarraging;
				result.synched.stayAtTarget = true;
			}
			else {
				srvHealingTarget = null;
				srvHealingTargetBarraging = false;
				result.synched.stayAtTarget = false;
			}
			
			return result;
		}

		public HealResult healLivingEntity(Level level, LivingEntity entity, StandEntity crazyDiamond, HealResult result) {
			LivingEntity toHeal = StandUtil.getStandUser(entity);
			// FIXME (1.16.5) disable it if the target is a dead body already
			if (entity.deathTime > 0) {
				// boolean resolveEffect = standEntity.getUser() != null && ResolveModeEffect.isInResolveEffect(standEntity.getUser());
				// if (!resolveEffect && entity.deathTime > 1 || entity.deathTime > 15) {
				// 	return false;
				// }

				toHeal.deathTime = Math.max(toHeal.deathTime - 2, 0);
				result.synched.deathTime = entity.deathTime;
				
				if (!level.isClientSide() && toHeal.deathTime <= 0 && toHeal.getHealth() <= 0) {
					toHeal.setHealth(0.001F);
					JojoModUtil.onLivingResurrect(toHeal);
				}
				result.synched.restoringHealth = true;
				result.barrageVisuals |= true;
				result.hpForExp = 1;
			}
			else {
				float healingSpeed = (float) healSpeedWithConfig(crazyDiamond);
				float health = toHeal.getHealth();
				float maxHealth = toHeal.getMaxHealth();
				result.synched.isTargetFullyHealed = true;
				
				if (toHeal.getHealth() < toHeal.getMaxHealth()) {
					result.synched.isTargetFullyHealed = false;
					result.synched.restoringHealth = true;
					result.barrageVisuals |= health < maxHealth * 0.5f;
					if (!level.isClientSide()) {
						float hpToHeal = 0.5F * healingSpeed;
						toHeal.setHealth(health + hpToHeal);
						result.hpForExp = hpToHeal;
					}
				}
				
				MobEffectInstance bleeding = toHeal.getEffect(ModStatusEffects.BLEEDING);
				if (bleeding != null) {
					result.synched.isTargetFullyHealed = false;
					result.synched.restoringHealth = true;
					result.barrageVisuals |= bleeding.getAmplifier() > 1;
					if (!level.isClientSide()) {
						int reduceBleedingTime = (int) (20 / healingSpeed);
						int reduceBleeding = MathUtil.fractionRandomInc(healingSpeed * 4);
						if (bleedingTimer == null) bleedingTimer = new BleedingTimer();
						// reduce bleeding by 5~6 ticks
						StatusEffectUtil.reduceEffect(toHeal, ModStatusEffects.BLEEDING, reduceBleeding, 0);
						if (bleedingTimer.tick(reduceBleedingTime) && bleeding.getAmplifier() > 0) {
							// once every 14 ticks, reduce bleeding level by 1, unless it's already at the lowest level
							StatusEffectUtil.reduceEffect(toHeal, ModStatusEffects.BLEEDING, 0, 1);
						}
						result.hpForExp += healingSpeed;
					}
				}
			}

			return result;
		}


		public static final EntityDataAccessor<HealResult.Synched> HEAL_RESULT = SynchedEntityData.defineId(
				HealingAction.class, ModEntityDataSerializers.CD_HEAL_RESULT.get());
		public static final DataParameter<BarrageVisuals> BARRAGE_VISUALS = DataParameter.defineId(
				HealingAction.class, ModEntityDataSerializers.BARRAGE_VISUALS.get(), BarrageVisuals.NOT_BARRAGING);
		public static class HealResult {
			public final Synched synched = new Synched();
			public float hpForExp;
			public boolean barrageVisuals;
			
			public void setIsRestoringHealth(boolean restoringHealth, boolean barrageVisuals) {
				this.synched.restoringHealth = restoringHealth;
				this.barrageVisuals = barrageVisuals;
			}
			
			public static class Synched {
				public ActionTarget target;
				public boolean restoringHealth;
				public boolean isTargetFullyHealed;
				public boolean stayAtTarget;
				public int deathTime;
				
				public static final int NO_DEATH_TIME_CHANGE = 67;
				
				public Synched() {
					this(ActionTarget.EMPTY, false, false, false, NO_DEATH_TIME_CHANGE);
				}
				
				public Synched(ActionTarget target, boolean restoringHealth, boolean isTargetFullyHealed, boolean keepTarget, int deathTime) {
					this.target = target;
					this.restoringHealth = restoringHealth;
					this.isTargetFullyHealed = isTargetFullyHealed;
					this.stayAtTarget = keepTarget;
					this.deathTime = deathTime;
				}
				
				@Override
				public boolean equals(Object obj) {
					if (obj.getClass() == HealResult.Synched.class) {
						HealResult.Synched other = (HealResult.Synched) obj;
						return this.target.equals(other.target) 
								&& this.restoringHealth == other.restoringHealth
								&& this.isTargetFullyHealed == other.isTargetFullyHealed
								&& this.stayAtTarget == other.stayAtTarget
								&& this.deathTime == other.deathTime;
					}
					return false;
				}
				
				@Override
				public int hashCode() {
					return Objects.hashCode(target, restoringHealth, isTargetFullyHealed, stayAtTarget, deathTime);
				}
				
				public static final StreamCodec<? super RegistryFriendlyByteBuf, HealResult.Synched> STREAM_CODEC = StreamCodec.composite(
						ActionTarget.STREAM_CODEC_UNRESOLVED_ENTITY_ID, heal -> heal.target, 
						ByteBufCodecs.BOOL, heal -> heal.restoringHealth, 
						ByteBufCodecs.BOOL, heal -> heal.isTargetFullyHealed, 
						ByteBufCodecs.BOOL, heal -> heal.stayAtTarget, 
						ByteBufCodecs.VAR_INT, heal -> heal.deathTime, 
						HealResult.Synched::new);
				
				public HealResult.Synched copy() {
					return new HealResult.Synched(this.target.copy(), this.restoringHealth, this.isTargetFullyHealed, this.stayAtTarget, this.deathTime);
				}
			}
		}
		
		@Override
		public void defineSynchedData(SynchedEntityData.Builder builder) {
			builder.define(HEAL_RESULT, new HealResult.Synched());
			BARRAGE_VISUALS.define(builder);
		}
		
		@Override
		public <T> void onSyncedDataUpdated(T oldValue, T newValue, EntityDataAccessor<T> dataKey) {
			if (dataKey == HEAL_RESULT) {
				onHealResultUpdated((HealResult.Synched) oldValue, (HealResult.Synched) newValue);
			}
			else if (dataKey == BARRAGE_VISUALS.param) {
				Level level = level();
				if (level.isClientSide() && performer instanceof StandEntity stand) {
					((BarrageVisuals) newValue).onSyncToClient((BarrageVisuals) oldValue, stand, 
							this, clBarrageVisualsTimer, 
							() -> BARRAGE_VISUALS.get(synchedData));
				}
			}
		}
		
		@Override
		public void extractAnim(LivingAnimState animVariables, LivingEntity performer, float partialTick) {
			if (!clBarrageVisualsTimer.extractAnim(animVariables, partialTick, this)) {
				super.extractAnim(animVariables, performer, partialTick);
			}
		}
		
		

		// TODO (CD heal) healSpeed config
		protected double healSpeedWithConfig(StandEntity standEntity) {
			return crazyDRestorationSpeed(standEntity)/* * healSpeed*/;
		}

	}

	public static double crazyDRestorationSpeed(StandEntity standEntity) {
		return standEntity.getAttackSpeed() * 0.05F + 0.175;
	}

	public static void addParticlesAround(Entity entity) {
		Level level = entity.level();
		if (level.isClientSide() && ClientGlobals.canSeeStands) {
			int particlesCount = Math.max(Mth.ceil(entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight()), 1);
			for (int i = 0; i < particlesCount; i++) {
				level.addParticle(ModParticles.CD_RESTORATION.get(), entity.getRandomX(1), entity.getRandomY(), entity.getRandomZ(1), 0, 0, 0);
			}
		}
	}

	public static class BleedingTimer {
		public int timer;

		public BleedingTimer() {
			this.timer = 0;
		}

		public boolean tick(int reduceEffectTime) {
			if (timer++ >= reduceEffectTime) {
				timer = 0;
				return true;
			}
			return false;
		}
	}

}
