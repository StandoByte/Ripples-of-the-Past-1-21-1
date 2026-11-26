package com.github.standobyte.jojoimpl.stands._entitybase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityLingeringSoundInstance;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.powersystem.Moveset;
import com.github.standobyte.jojo.powersystem.Power;
import com.github.standobyte.jojo.powersystem.PowerClass;
import com.github.standobyte.jojo.powersystem.ability.Ability;
import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.AbilityType;
import com.github.standobyte.jojo.powersystem.ability.AbilityUsageGroup;
import com.github.standobyte.jojo.powersystem.ability.condition.AvailableAbilities;
import com.github.standobyte.jojo.powersystem.entityaction.ActionPhase;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.entityaction.LivingComponentAction;
import com.github.standobyte.jojo.powersystem.entityaction.type.EntityActionType;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntityAbility;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandOffsetFromUser;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandStatFormulas;
import com.github.standobyte.jojo.subsystems.ServerBlockDestroyTracker;
import com.github.standobyte.jojo.subsystems.ServerBlockDestroyTracker.BlockBreakResult;
import com.github.standobyte.jojo.subsystems.entity_grab.LivingComponentGrab;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.subsystems.target.ActionTarget.TargetType;
import com.github.standobyte.jojo.subsystems.target.ActionTargetAim;
import com.github.standobyte.jojo.subsystems.target.AimingEntity;
import com.github.standobyte.jojo.subsystems.target.HitResultUtil;
import com.github.standobyte.jojo.util.OOPMoment;
import com.github.standobyte.jojo.util.functions.FriendlyFireCheck;
import com.github.standobyte.jojo.util.functions.JojoModUtil;
import com.github.standobyte.v1_21_4_stuff.missingmethods._EntitySelector;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class StandEntityPunchAbility extends StandEntityAbility {

	public StandEntityPunchAbility(AbilityType<?> abilityType, AbilityId abilityId) {
		super(abilityType, abilityId, StandEntityPunch::new);
		usageGroup = AbilityUsageGroup.COMBAT;
		setDefaultPhaseLength(ActionPhase.WINDUP, 4);
		setDefaultPhaseLength(ActionPhase.PERFORM, 2);
		setDefaultPhaseLength(ActionPhase.RECOVERY, 20);
		noFinisherBarDecay = true;
		isBufferedAsBaseAbility = true;
	}
	
	@Override
	public Ability replaceWithSubAbility(Power<?> context, AvailableAbilities abilities) {
		StandPower standPower = PowerClass.STAND.cast(context);
		
		if (standPower != null) {
			StandEntity standEntity = standPower.getSummonedStandEntity();
			if (standEntity != null) {
				if (LivingComponentGrab.getEntityGrabbedBy(standEntity) != null) {
					return abilities.getContextVariation("grab_punch");
				}
			}
		}
		
		Ability punch = getComboPunch(standPower);
		if (punch != null) return punch;
		
		return super.replaceWithSubAbility(context, abilities);
	}
	
	
	@Override
	public void initActionFromConfig(EntityActionInstance action, Level level, LivingEntity standUser, LivingEntity standEntity) {
		super.initActionFromConfig(action, level, standUser, standEntity);
		if (!level.isClientSide() && standEntity instanceof StandEntity stand) {
			action.phasesLength.put(ActionPhase.WINDUP, StandStatFormulas.getLightAttackWindup(
					stand.getAttackSpeed(), stand.getFinisherMeter(), stand.getCurStandAction() == null));
		}
	}
	
	public static class StandEntityPunch extends EntityActionInstance {
		protected boolean playedSwingSound;
		protected boolean playedStandCrySound;

		public StandEntityPunch(EntityActionType ability) {
			super(ability);
		}
		
		@Override
		public void onActionSet(EntityActionInstance prevAction) {
			playedStandCrySound = prevAction != null;
			setStandOffset(0, 2, StandOffsetFromUser.Rotations.HEAD_XY, false);
			keepStandAimedAtTarget();
			aimAs = AimingEntity.STAND;
		}
		
		@Override
		public void actionTick() {
			Level level = performer.level();
			if (level.isClientSide() && ClientGlobals.canHearStands && !(playedSwingSound && playedStandCrySound) && performer instanceof StandEntity stand) {
				if (!playedSwingSound) {
					// how many ticks are left before the start of the 'perform' phase (when actionPerformStart() is called)
					int ticksDiff = (int) (calcFullTicks(ActionPhase.PERFORM, 0) - getFullTicksPassed());
					if (ticksDiff <= 2) {
						level.playLocalSound(stand.getX(), stand.getEyeY(), stand.getZ(), ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.STAND_PUNCH_SWING.get(), stand), 
								stand.getSoundSource(), 1, 1, false);
						playedSwingSound = true;
					}
				}
				
				if (!playedStandCrySound) {
					if (!stand.isArmsOnlyMode()) {
						ClientsideSoundsHelper.playNonVanillaClassSound(new EntityLingeringSoundInstance(ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.STAND_PUNCH_CRY.get(), stand), 
								stand.getSoundSource(), 1, 1, stand, stand.level()));
					}
					playedStandCrySound = true;
				}
			}
		}
		
		@Override
		public void actionPerformStart() {
			Level level = level();
			if (performer instanceof StandEntity stand) {
				ActionTarget target = getPunchTarget(stand);
				if (!level.isClientSide()) {
					StandPower standPower = StandPower.get(getPowerUser());
					
					if (playHitSound(target, level)) {
						StandUtil.broadcastSound((ServerLevel) level, target.getCenterPos(), 
								ModSoundEvents.STAND_PUNCH_LIGHT, true, standPower, 
								stand.getSoundSource(), 1, 1);
					}

	                DamageSource dmgSource = makePunchDamageSource();
					standPunch(target, dmgSource, 
							() -> hitEntity(target, dmgSource, level, stand), 
							() -> hitBlock(target, level, stand));

					stand.addFinisherMeter(0.2f);
					standPower.consumeStamina(10);
				}
				/*
				 *  During the punch, the Stand entity keeps rotating towards the target (keepStandAimedAtTarget()).
				 *  Additionally, when we set aimAs == AimingEntity.STAND, 
				 *  effectively this makes the Stand locked on the target entity after the punch,
				 *  because the Stand keeps aiming at *its* direction rather than the player's.
				 *  Here, if the Stand does not hit an entity, we reset this field to AimingEntity.CAMERA_ENTITY, 
				 *  resetting the aim back to the default.
				 */
				if (target.getType() == TargetType.ENTITY) {
					standRotationTarget = target;
				}
				else {
					aimAs = AimingEntity.CAMERA_ENTITY;
				}
			}
		}
		
		protected boolean hitEntity(ActionTarget target, DamageSource dmgSource, Level level, StandEntity stand) {
			Entity targetEntity = target.getMainEntity();
			if (targetEntity instanceof LivingEntity targetLiving) {
				float dmgAmount = StandStatFormulas.getLightAttackDamage(stand.getAttackDamage());
				if (standEntityAttack(stand, targetLiving, dmgSource, dmgAmount)) {
					stand.addFinisherMeter(0.2f);
					return true;
				}
			}
			
			return false;
		}
		
		protected boolean hitBlock(ActionTarget target, Level level, StandEntity stand) {
			BlockPos blockPos = target.getBlockPos();
			BlockState blockState = level.getBlockState(blockPos);
			if (JojoModUtil.canEntityDestroy(level, blockPos, blockState, stand)) {
				double standStrength = stand.getAttackDamage();
				float blockDamage = (float) standStrength * StandStatFormulas.getBlockMiningEfficiency(standStrength) * 0.05f;
				float blockHardness = StandStatFormulas.getBlockHardness(standStrength, blockState, level, blockPos);
				
				BlockBreakResult blockPunch = ServerBlockDestroyTracker.addBlockDestroyProgress((ServerLevel) level, stand, 
						blockPos, blockState, blockDamage / blockHardness);
				if (blockPunch.progressNew >= 1) {
					boolean dropBlock = !isUserCreative();
					level.destroyBlock(blockPos, dropBlock, stand);
					blockDamage -= blockPunch.progressAdded * blockHardness;
					
					// add cracks to the blocks around
					if (blockDamage > 0) {
						float aroundDamageTotal = blockDamage;
						List<BlockPosState> blocksAround = new ArrayList<>(25);
						BlockPos.MutableBlockPos nearbyPos = new BlockPos.MutableBlockPos();
						int centerX = blockPos.getX();
						int centerY = blockPos.getY();
						int centerZ = blockPos.getZ();
						for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
							int manhattanDist = Math.abs(x) + Math.abs(y) + Math.abs(z);
							if (manhattanDist > 0 && manhattanDist < 3) {
								nearbyPos.set(centerX + x, centerY + y, centerZ + z);
								BlockState nearbyState = level.getBlockState(nearbyPos);
								if (!nearbyState.isEmpty() && nearbyState.getDestroySpeed(level, nearbyPos) > 0) {
									blocksAround.add(new BlockPosState(nearbyPos.immutable(), nearbyState, manhattanDist));
								}
							}
						}
						if (!blocksAround.isEmpty()) {
							Collections.shuffle(blocksAround);
							for (BlockPosState block : blocksAround) {
								blockHardness = StandStatFormulas.getBlockHardness(standStrength, block.blockState, level, block.blockPos);
								float multiplier = (0.5f + 0.5f * OOPMoment.RANDOM.nextFloat()) / block.manhattanDist;
								float damageToDeal = Math.min(blockDamage, aroundDamageTotal / blocksAround.size() * multiplier);
								blockPunch = ServerBlockDestroyTracker.addBlockDestroyProgress((ServerLevel) level, stand, 
										block.blockPos, block.blockState, damageToDeal / blockHardness, false);
								blockDamage -= blockPunch.progressAdded * blockHardness;
								if (blockDamage <= 0) break;
							}
						}
					}
				}
				return true;
			}
			
			return false;
		}
		protected static record BlockPosState(BlockPos blockPos, BlockState blockState, int manhattanDist) {}
		
		protected ActionTarget getPunchTarget(StandEntity stand) {
			if (isGrabVariation()) {
				return new ActionTarget(LivingComponentGrab.getEntityGrabbedBy(stand));
			}
			return StandEntityPunchAbility.getStandTargetForPunch(stand);
		}
		
		
		@Override
		public boolean savePrevPoseForAnimTransition(EntityActionInstance prevAction) {
			return prevAction instanceof StandEntityPunch;
		}
		
	}
	
	
	public static ActionTarget getStandTargetForPunch(StandEntity stand) {
		ActionTargetAim aimFromClient = LivingComponentAction.getAim(stand);
		if (aimFromClient != null) {
			ActionTarget target = aimFromClient.getTarget();
			if (!target.isEmpty(stand.level())) {
				return target;
			}
		}
		return aimAtTargetInFront(stand);
	}
	
	public static ActionTarget aimAtTargetInFront(StandEntity stand) {
		return HitResultUtil.clipEntityLook(stand, entity -> StandEntityPunchAbility.canStandHit(stand, entity), 0);
	}
	
	public static boolean canStandHit(StandEntity stand, Entity target) {
		return canStandPick(stand, target) && FriendlyFireCheck.isAllowedToHurt(stand, target);
	}
	
	// TODO make stand entities not pickable, add a separate OR predicate to CAN_BE_PICKED
	public static boolean canStandPick(StandEntity stand, Entity target) {
		if (!_EntitySelector.CAN_BE_PICKED.test(target)) {
			return false;
		}
		LivingEntity user = stand.getUser();
		return !target.isPassengerOfSameVehicle(user);
	}
	
	public static boolean playHitSound(ActionTarget target, Level level) {
		if (target.isEmpty(level)) {
			return false;
		}
		return switch (target.getType()) {
			case ENTITY -> true;
			case BLOCK -> {
				BlockPos blockPos = target.getBlockPos();
				BlockState blockState = level.getBlockState(blockPos);
				yield blockState.getDestroySpeed(level, blockPos) != 0;
			}
			case EMPTY -> false;
		};
	}
	
	
	// 
	
	protected String[] comboPunchNames;
	@Nullable
	protected Ability getComboPunch(StandPower standPower) {
		if (standPower == null) return null;
		
		Moveset moveset = standPower.getMoveset();
		StandEntity standEntity = standPower.getSummonedStandEntity();
		
		if (this.isSubAbility) return null;

		if (this.comboPunchNames == null) {
			String baseName = this.name();
			int punchesCount = 1;
			for (int i = 2; ; i++) {
				String comboPunchName = baseName + i;
				if (moveset.getAbility(comboPunchName) != null) {
					punchesCount = i;
				}
				else break;
			}
			comboPunchNames = new String[punchesCount];
			comboPunchNames[0] = baseName;
			for (int i = 1; i < comboPunchNames.length; i++) {
				comboPunchNames[i] = baseName + String.valueOf(i + 1);
			}
		}
		
		int startFromPunch = 0;
		if (standEntity != null) {
			AbilityId curAbility = LivingComponentAction.getComponent(standEntity).comboString.getLast();
			if (curAbility != null) {
				String actionName = curAbility.nameInMoveset();
				for (int i = 0; i < comboPunchNames.length; i++) {
					if (comboPunchNames[i].equals(actionName)) {
						startFromPunch = i + 1;
						break;
					}
				}
			}
		}
		
		int size = comboPunchNames.length;
		for (int i = 0; i < size; i++) {
			int index = (startFromPunch + i) % size;
			String nextPunchName = comboPunchNames[index];
			Ability nextPunch = moveset.getAbility(nextPunchName);
			if (nextPunch != null && nextPunch.isAbilityAvailable(standPower)) {
				return nextPunch;
			}
		}
		
		return null;
	}

}
