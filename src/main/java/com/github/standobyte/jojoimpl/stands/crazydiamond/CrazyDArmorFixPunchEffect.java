package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.UUID;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityLingeringSoundInstance;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.effect.StandEffectInstance;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracker;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracking;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.util.functions.JojoModUtil;
import com.github.standobyte.jojo.util.objects_java.TickDeltaCounter;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class CrazyDArmorFixPunchEffect extends StandEffectInstance {
	protected int healTimer = -1;
	protected boolean clPlayedSound = false;
	protected SoundSource clSoundSource;
	protected StandInstance clSoundStandSkin;

	public CrazyDArmorFixPunchEffect(EntityCustomEffectType<?> effectType) {
		super(effectType);
		isFromStandAction = true;
	}
	
	@Override
	protected void start() {}
	
	private ItemTracker itemTracker;
	private UUID itemTrackerId;
	private static final EquipmentSlot[] ARMOR_SLOTS_ORDER = new EquipmentSlot[] {
			EquipmentSlot.CHEST,
			EquipmentSlot.HEAD,
			EquipmentSlot.LEGS,
			EquipmentSlot.FEET
	};
	@Override
	public void punchTargetPost(EntityActionInstance action, ActionTarget target, boolean success, float damageDealt) {
		if (success && target.getEntity() instanceof LivingEntity targetLiving) {
			for (EquipmentSlot slot : ARMOR_SLOTS_ORDER) {
				ItemStack wornArmor = targetLiving.getItemBySlot(slot);
				if (!wornArmor.isEmpty()) {
					ServerLevel level = (ServerLevel) this.level;
					ItemTracking trackingSystem = ItemTracking.getItemTracking(level);
					
					itemTracker = trackingSystem.startTracking(wornArmor, level);
					ItemTracker.onTrackedItemEquipped(targetLiving, wornArmor, itemTracker, slot);
					itemTrackerId = itemTracker.trackerId;
					setTargetEntity(targetLiving);
					healTimer = 20;
					break;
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
			
			LivingEntity stand = standAction.getPerformer();
			if (stand == null || !stand.isAlive()) {
				remove();
				return;
			}
			
			if (target != null) {
				if (itemTracker == null && itemTrackerId != null) {
					itemTracker = ItemTracking.getItemTracker(itemTrackerId, level);
				}
				if (itemTracker == null) {
					remove();
					return;
				}

				
				if (healTimer > 0) {
					healTimer--;
				}
				else if (healTimer == 0) {
					Entity itemEntity = itemTracker.getAtEntity(level);
					if (itemEntity != null) {
						Vec3 vecToStand = stand.getEyePosition().subtract(itemEntity.getEyePosition());
						// FIXME
						/*
						 * make a better way to detect when to stop the effect
						 * fix the overshooting
						 * 
						 * temporary durability reduction on the item
						 * an "armor piece" in CD's arm while it's being fixed
						 * particles on the item being fixed
						 */
						if (vecToStand.lengthSqr() <= 0.25) {
							remove();
							return;
						}
						Vec3 motionVec = vecToStand.normalize().scale(CrazyDAnchorBlockAbility.MOVEMENT_SPEED);
						itemEntity.setDeltaMovement(motionVec);
						itemEntity.hurtMarked = true;
						itemEntity.fallDistance = 0;
						JojoModUtil.forceSyncMotion(itemEntity);
					}
				}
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
		if (!level.isClientSide()) {
			if (itemTrackerId != null) {
				ItemTracking itemTracking = ItemTracking.getItemTracking(level);
				itemTracking.stopTracking(itemTrackerId, ((ServerLevel) level));
			}
		}
		else {
			if (clPlayedSound && clSoundSource != null && clSoundStandSkin != null) {
				LivingEntity targetEntity = getTargetLiving();
				if (targetEntity != null && targetEntity.isAlive()) {
					ClientsideSoundsHelper.playNonVanillaClassSound(new EntityLingeringSoundInstance(ClientsideSoundsHelper.withStandSkin(
							ModSoundEvents.CRAZY_DIAMOND_FIX_ENDED.get(), clSoundStandSkin), 
							clSoundSource, 1, 1, targetEntity, level));
				}
			}
		}
	}


	protected TickDeltaCounter clientParticlesArm = new TickDeltaCounter();
	@Override
	public void onFrame(float tickDelta) {
		if (ClientGlobals.canSeeStands) {
			CrazyDMishealingPunchEffect.addParticlesOnFist(this, tickDelta, clientParticlesArm, HumanoidArm.RIGHT);
		}
	}


	@Override
	protected void writeAdditionalSaveData(CompoundTag nbt) {
		super.writeAdditionalSaveData(nbt);
		if (itemTrackerId != null) {
			nbt.putUUID("ItemTrackerId", itemTrackerId);
		}
		nbt.putInt("HealTimer", healTimer);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag nbt) {
		super.readAdditionalSaveData(nbt);
		if (nbt.hasUUID("ItemTrackerId")) {
			itemTrackerId = nbt.getUUID("ItemTrackerId");
		}
		healTimer = nbt.getInt("HealTimer");
	}

}
