package com.github.standobyte.jojoimpl.stands._entitybase;

import java.util.Optional;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.entityanim.LivingAnimState;
import com.github.standobyte.jojo.client.entityanim.LivingAnimState.AnimSource;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.customobjects.DamageSourceModified;
import com.github.standobyte.jojo.entityattachment.syncheddata.DataParameter;
import com.github.standobyte.jojo.entityattachment.syncheddata.SynchedDataHelper;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.powersystem.Power;
import com.github.standobyte.jojo.powersystem.PowerClass;
import com.github.standobyte.jojo.powersystem.ability.Ability;
import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.AbilityType;
import com.github.standobyte.jojo.powersystem.ability.AbilityUsageGroup;
import com.github.standobyte.jojo.powersystem.ability.condition.AvailableAbilities;
import com.github.standobyte.jojo.powersystem.ability.condition.ConditionCheck;
import com.github.standobyte.jojo.powersystem.entityaction.ActionAnimIdentifier;
import com.github.standobyte.jojo.powersystem.entityaction.ActionPhase;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.entityaction.type.EntityActionType;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil.StandStat;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntityAbility;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandOffsetFromUser;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandStatFormulas;
import com.github.standobyte.jojo.subsystems.ServerBlockDestroyTracker;
import com.github.standobyte.jojo.subsystems.entity_grab.LivingComponentGrab;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.subsystems.target.AimingEntity;
import com.github.standobyte.jojo.util.functions.JojoModUtil;
import com.github.standobyte.jojo.util.functions_network.StreamCodecs;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class StandEntityBarrageAbility extends StandEntityAbility {

	public StandEntityBarrageAbility(AbilityType<?> abilityType, AbilityId abilityId) {
		super(abilityType, abilityId, StandEntityBarrage::new);
		usageGroup = AbilityUsageGroup.COMBAT;
		setDefaultPhaseLength(ActionPhase.PERFORM, StandStatFormulas.getBarrageMaxDuration(8));
		setDefaultPhaseLength(ActionPhase.RECOVERY, RECOVERY_LENGTH);
		noFinisherBarDecay = true;
	}
	
	@Override
	public ConditionCheck checkSpecificConditions(Power<?> context) {
		double standAttackSpeed = StandUtil.getPhysicalStatValue((StandPower) context, StandStat.ATTACK_SPEED);
		float hits = StandStatFormulas.getBarrageHitsPerSecond(standAttackSpeed);
		if (hits <= 0) {
			return ConditionCheck.createNegative("stand_too_slow");
		}
		return super.checkSpecificConditions(context);
	}
	
	@Override
	public Ability replaceWithSubAbility(Power<?> context, AvailableAbilities abilities) {
		StandPower standPower = PowerClass.STAND.cast(context);
		if (standPower != null) {
			StandEntity standEntity = standPower.getSummonedStandEntity();
			if (standEntity != null) {
				if (LivingComponentGrab.getEntityGrabbedBy(standEntity) != null) {
					return abilities.getContextVariation("grab_barrage");
				}
			}
		}
		
		return super.replaceWithSubAbility(context, abilities);
	}
	
	
	@Override
	public void initActionFromConfig(EntityActionInstance action, Level level, 
			LivingEntity powerUser, LivingEntity performer) {
		super.initActionFromConfig(action, level, powerUser, performer);
		if (!level.isClientSide() && performer instanceof StandEntity stand) {
//			if (powerUser instanceof Player player && player.getAbilities().instabuild) {
//				action.phasesLength.put(ActionPhase.PERFORM, 999999);
//				action.phasesLength.put(ActionPhase.RECOVERY, 0);
//			}
//			else {
				action.phasesLength.put(ActionPhase.PERFORM, StandStatFormulas.getBarrageMaxDuration(stand.getDurability()));
//			}
		}
	}
	
	public static class StandEntityBarrage extends EntityActionInstance {
		public int hitsThisTick;
		@Nullable protected Vec3 hitSoundPos;

		public StandEntityBarrage(EntityActionType ability) {
			super(ability);
		}
		
		@Override
		public void onActionSet(EntityActionInstance prevAction) {
			setStandOffset(0, 1.5, StandOffsetFromUser.Rotations.HEAD_XY, true);
			aimAs = AimingEntity.STAND;
			Level level = performer.level();
			if (performer instanceof StandEntity stand) {
				if (level.isClientSide()) {
					if (!stand.isArmsOnlyMode()) {
						ClientsideSoundsHelper.playNonVanillaClassSound(new EntityStoppableSoundInstance(ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.STAND_BARRAGE_CRY.get(), stand), 
								stand.getSoundSource(), 1, 1, stand, level.random.nextLong(), 
								() -> this.isOver() || this.phase != ActionPhase.PERFORM));
					}
				}
			}
		}
		
		@Override
		public void onSetPhase(ActionPhase newPhase) {
			userWalkSpeed = newPhase == ActionPhase.PERFORM ? 0.6f : 1;
		}

		@Override
		public void actionTick() {
			Level level = performer.level();
			
			if (isGrabVariation() && !level.isClientSide() && getPhase() == ActionPhase.PERFORM) {
				LivingEntity grabbedEntity = LivingComponentGrab.getEntityGrabbedBy(performer);
				if (grabbedEntity == null || !grabbedEntity.isAlive()) {
					setPhaseStart(ActionPhase.RECOVERY);
					syncPhaseChanges();
					return;
				}
			}
			
			if (getPhase() == ActionPhase.PERFORM && performer instanceof StandEntity stand) {
				hitsThisTick = (int) getHitsPerTick(stand);
				
				StandPower standPower = StandPower.get(getPowerUser());
				if (level.isClientSide()) {
					if (ClientGlobals.canHearStands) {
						level.playLocalSound(stand.getX(), stand.getEyeY(), stand.getZ(), ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.STAND_PUNCH_BARRAGE_SWING.get(), stand), 
								stand.getSoundSource(), 1, 1, false);
					}
				}
				else {
					ActionTarget target = getPunchTarget(stand);

					if (StandEntityPunchAbility.playHitSound(target, level)) {
						hitSoundPos = target.getCenterPos();
					}
					if (curPhaseTick % HIT_SOUNDS_INTERVAL == 0 && hitSoundPos != null) {
						StandUtil.broadcastSound((ServerLevel) level, hitSoundPos, 
								ModSoundEvents.STAND_PUNCH_BARRAGE, true, standPower, 
								stand.getSoundSource(), 
								getSoundVolume(stand), getSoundPitch(stand));
						hitSoundPos = null;
					}

					DamageSource dmgSource = makePunchDamageSource();
					((DamageSourceModified) dmgSource).jojo_ripples$modifyKnockback(0, 0.1f);
					standPunch(target, dmgSource, 
							() -> hitEntity(target, dmgSource, level, stand), 
							() -> hitBlock(target, level, stand));
				}
				if (standPower != null) {
					standPower.consumeStamina(4, true);
				}
			}
		}
		
		@Override
		public void onButtonStopHold() {
			startRecovery();
		}
		
		@Override
		public boolean canBeCancelledInto(EntityActionType cancellingAbility) {
			return cancellingAbility != null && cancellingAbility != this.ability;
		}
		
		protected float getHitsPerTick(StandEntity stand) {
			float hitsPerSec = StandStatFormulas.getBarrageHitsPerSecond(stand.getAttackSpeed());
			float hitsPerTick = hitsPerSec / 20;
			int curTick = (curPhaseTick - 1) % 20 + 1; // 1~20
			float value = (hitsPerTick * curTick) - (int) (hitsPerTick * (curTick - 1));
			if (isGrabVariation()) {
				value *= 0.5f; // the left arm is busy, duh
			}
			return value;
		}
		
		protected ActionTarget getPunchTarget(StandEntity stand) {
			if (isGrabVariation()) {
				return new ActionTarget(LivingComponentGrab.getEntityGrabbedBy(stand));
			}
			return StandEntityPunchAbility.aimAtPunchTarget(stand);
		}
		
		protected boolean hitEntity(ActionTarget target, DamageSource dmgSource, Level level, StandEntity stand) {
			Entity targetEntity = target.getMainEntity();
			if (targetEntity instanceof LivingEntity targetLiving) {
				float dmgAmount = StandStatFormulas.getBarrageHitDamage(stand.getAttackDamage()) * hitsThisTick;
				standEntityAttack(stand, targetEntity, dmgSource, dmgAmount);
				
				stand.addFinisherMeter(0.005f * hitsThisTick);
				return true;
			}
			
			return false;
		}
		
		protected boolean hitBlock(ActionTarget target, Level level, StandEntity stand) {
			BlockPos blockPos = target.getBlockPos();
			BlockState blockState = level.getBlockState(blockPos);
			if (JojoModUtil.canEntityDestroy(level, blockPos, blockState, stand)) {
				double standStrength = stand.getAttackDamage();
				double standSpeed = stand.getAttackSpeed();
				
				float blockHardnessForStand = StandStatFormulas.getBlockHardness(standStrength, blockState, level, blockPos);
				if (blockHardnessForStand >= 0) {
					float standEfficiency = StandStatFormulas.getBarrageBlockMiningEfficiency(standStrength, standSpeed);
					float destroyProgress = standEfficiency / (blockHardnessForStand * 100);
					
					boolean breakBlock = blockHardnessForStand == 0 || ServerBlockDestroyTracker.addBlockDestroyProgress((ServerLevel) level, stand, 
							blockPos, blockState, destroyProgress).progressNew >= 1;
							if (breakBlock) {
								boolean dropBlock = !isUserCreative();
								level.destroyBlock(blockPos, dropBlock, stand);
							}
				}
				
				if (blockHardnessForStand != 0) {
					if (curPhaseTick % 2 == 0) {
						SoundType blockSounds = blockState.getSoundType(level, blockPos, stand);
						level.playSound(null, blockPos, blockSounds.getHitSound(), SoundSource.BLOCKS, 
								(blockSounds.getVolume() + 1.0F) / 8.0F, blockSounds.getPitch() * 0.5F);
					}
				}
			}
			
			return true;
		}
		
	}
	
	public static final int HIT_SOUNDS_INTERVAL = 3;
	public static final int RECOVERY_LENGTH = 10;
	
	public static float getSoundVolume(LivingEntity stand) {
		return 0.75f;
	}
	
	public static float getSoundPitch(StandEntity stand) {
		return 1.8F - (float) stand.getAttackDamage() * 0.05F + stand.getRandom().nextFloat() * 0.2F;
	}
	
	
	
	public static class BarrageVisualsAnimTimer {
		public ActionAnimIdentifier animId;
		public int recoveryLength; 
		public boolean useAnim = false;
		public ActionPhase animPhase;
		public int animTickCount;
		
		public BarrageVisualsAnimTimer() {
			this(ActionAnimIdentifier.getOrCreate("barrage"), RECOVERY_LENGTH);
		}
		
		public BarrageVisualsAnimTimer(ActionAnimIdentifier animId) {
			this(animId, RECOVERY_LENGTH);
		}
		
		public BarrageVisualsAnimTimer(ActionAnimIdentifier animId, int recoveryLength) {
			this.animId = animId;
			this.recoveryLength = recoveryLength;
		}
		
		public boolean extractAnim(LivingAnimState animVariables, float partialTick, EntityActionInstance action) {
			if (this.useAnim) {
				animVariables.animSet = action.getEntityAnimSet();
				animVariables.animId = this.animId;
				animVariables.animSource = AnimSource.DEFAULT_ANIM_LOADER;
				animVariables.time = -1;
				animVariables.actionPhase = this.animPhase;
				animVariables.phaseTime = this.animTickCount + partialTick;
				animVariables.phaseCompletion = animPhase == ActionPhase.RECOVERY ? animVariables.phaseTime / this.recoveryLength : -1;
				return true;
			}
			return false;
		}
	}
	
	public static record BarrageVisuals(boolean isBarraging, Optional<Vec3> hitPos) {
		public static final BarrageVisuals NOT_BARRAGING = new BarrageVisuals(false, Optional.empty());
		
		
		public void onSyncToClient(BarrageVisuals oldValue, StandEntity stand, 
				EntityActionInstance standAction, BarrageVisualsAnimTimer mutableTimer, 
				DataParameter<BarrageVisuals> BARRAGE_VUSUALS_param, SynchedDataHelper actionSynchedData) { // somewhat cursed
			Level level = stand.level();
			if (level.isClientSide()) {
				if (this.isBarraging != oldValue.isBarraging) {
					if (this.isBarraging) {
						if (ClientGlobals.canHearStands && !stand.isArmsOnlyMode()) {
							ClientsideSoundsHelper.playNonVanillaClassSound(new EntityStoppableSoundInstance(ClientsideSoundsHelper.withStandSkin(
									ModSoundEvents.STAND_BARRAGE_CRY.get(), stand), 
									stand.getSoundSource(), 1, 1, stand, level.random.nextLong(), 
									() -> standAction.isOver() || standAction.phase != ActionPhase.PERFORM || !BARRAGE_VUSUALS_param.get(actionSynchedData).isBarraging()));
						}
						
						mutableTimer.useAnim = true;
						mutableTimer.animTickCount = 0;
						mutableTimer.animPhase = ActionPhase.PERFORM;
					}
					else {
						mutableTimer.animTickCount = 0;
						mutableTimer.animPhase = ActionPhase.RECOVERY;
					}
				}
			}
		}
		
		public void clientTick(StandEntity stand, BarrageVisualsAnimTimer mutableTimer) {
			Level level = stand.level();
			if (level.isClientSide()) {
				if (this.isBarraging) {
					if (ClientGlobals.canHearStands) {
						level.playLocalSound(stand.getX(), stand.getEyeY(), stand.getZ(), ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.STAND_PUNCH_BARRAGE_SWING.get(), stand), 
								stand.getSoundSource(), 1, 1, false);
						
						if (stand.tickCount % HIT_SOUNDS_INTERVAL == 0 && hitPos.isPresent()) {
							Vec3 hitSoundPos = hitPos.get();
							level.playLocalSound(hitSoundPos.x, hitSoundPos.y, hitSoundPos.z, ClientsideSoundsHelper.withStandSkin(
									ModSoundEvents.STAND_PUNCH_BARRAGE.get(), stand), 
									stand.getSoundSource(), 
									getSoundVolume(stand), getSoundPitch(stand), false);
						}
					}
				}
				
				if (mutableTimer.useAnim) {
					++mutableTimer.animTickCount;
					if (mutableTimer.animPhase == ActionPhase.RECOVERY && mutableTimer.animTickCount >= RECOVERY_LENGTH) {
						mutableTimer.useAnim = false;
					}
				}
			}
		}
		
		
		public static final StreamCodec<? super RegistryFriendlyByteBuf, BarrageVisuals> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, obj -> obj.isBarraging, 
				StreamCodecs.VEC_3D_APPROX.apply(ByteBufCodecs::optional), obj -> obj.hitPos, 
				BarrageVisuals::new);
	}

}
