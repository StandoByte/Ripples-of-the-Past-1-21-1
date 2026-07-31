package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.UUID;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityLingeringSoundInstance;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.entityattachment.syncheddata.SyncedDataHolderExtended;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.entityaction.LivingComponentAction;
import com.github.standobyte.jojo.powersystem.standpower.StandInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.effect.StandEffectInstance;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracker;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracking;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.util.functions.JojoModUtil;
import com.github.standobyte.jojo.util.functions.MathUtil;
import com.github.standobyte.jojo.util.objects_java.TickDeltaCounter;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class CrazyDArmorFixPunchEffect extends StandEffectInstance implements SyncedDataHolderExtended {
	public static final EntityDataAccessor<Integer> ARMOR_SLOT_BEING_FIXED = SynchedEntityData.defineId(CrazyDArmorFixPunchEffect.class, EntityDataSerializers.INT);
	public static final EntityDataAccessor<Integer> TRACKER_ITEM_ID = SynchedEntityData.defineId(CrazyDArmorFixPunchEffect.class, EntityDataSerializers.INT);
	
	protected int healTimer = -1;
	protected boolean clPlayedSound = false;
	protected SoundSource clSoundSource;
	protected StandInstance clSoundStandSkin;
	
	private ItemTracker itemTracker;
	private UUID itemTrackerId;

	public CrazyDArmorFixPunchEffect(EntityCustomEffectType<?> effectType) {
		super(effectType);
		isFromStandAction = true;
	}

	@Override
	public void defineSynchedData(Builder builder) {
		builder.define(ARMOR_SLOT_BEING_FIXED, 0);
		builder.define(TRACKER_ITEM_ID, -1);
	}
	
	@Override
	protected void start() {}
	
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
			
			EntityActionInstance curAction = LivingComponentAction.getCurEntityAction(stand);
			if (curAction != null && curAction != standAction) {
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
						// FIXME
						/*
						 * temporary durability reduction on the item
						 * an "armor piece" in CD's arm while it's being fixed
						 * particles on the item being fixed
						 */
						double dist = MathUtil.getAABBDistance(stand.getBoundingBox(), itemEntity.getBoundingBox());
						if (dist <= 1.75) {
							itemEntity.setDeltaMovement(Vec3.ZERO);
							JojoModUtil.forceSyncMotion(itemEntity);
							remove();
							return;
						}

						Vec3 standPos = stand.getEyePosition();
						Vec3 targetPos = itemEntity.getEyePosition().add(0, -0.5, 0);
						Vec3 motionVec = standPos.subtract(targetPos).normalize()
								.scale(Math.min(CrazyDAnchorBlockAbility.MOVEMENT_SPEED * 0.75, dist));
						itemEntity.setDeltaMovement(motionVec);
						itemEntity.fallDistance = 0;
						JojoModUtil.forceSyncMotion(itemEntity);
						
						EquipmentSlot slot = null;
						if (itemEntity instanceof LivingEntity livingTarget) {
							ItemStack trackedItem = itemTracker.getItem();
							if (!trackedItem.isEmpty()) {
								for (EquipmentSlot armorSlot : ARMOR_SLOTS_ORDER) {
									ItemStack equippedArmor = livingTarget.getItemBySlot(armorSlot);
									if (equippedArmor == trackedItem) {
										slot = armorSlot;
										break;
									}
								}
							}
						}
						synchedData.set(ARMOR_SLOT_BEING_FIXED, indexArmorSlotBeingFixed(slot));
						synchedData.set(TRACKER_ITEM_ID, itemEntity.getId());
					}
					else {
						synchedData.set(ARMOR_SLOT_BEING_FIXED, indexArmorSlotBeingFixed(null));
						synchedData.set(TRACKER_ITEM_ID, -1);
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

	
	private static int indexArmorSlotBeingFixed(@Nullable EquipmentSlot slot) {
		return slot != null ? slot.ordinal() + 1 : 0;
	}
	
	@Nullable private static EquipmentSlot getArmorSlotBeingFixed(int synchedIndex) {
		EquipmentSlot[] values = EquipmentSlot.values();
		return synchedIndex > 0 && synchedIndex < values.length ? values[synchedIndex] : null;
	}

	private Entity clTargetEntityRef;
	private EquipmentSlot clTargetEntityArmorSlot;
	@Override
	public <T> void onSyncedDataUpdated(T oldValue, T newValue, EntityDataAccessor<T> dataAccessor) {
		if (level.isClientSide()) {
			if (dataAccessor == ARMOR_SLOT_BEING_FIXED) {
				clTargetEntityArmorSlot = getArmorSlotBeingFixed((int) newValue);
			}
			else if (dataAccessor == TRACKER_ITEM_ID) {
				clTargetEntityRef = level.getEntity((int) newValue);
			}
		}
	}
	

	protected TickDeltaCounter clientParticlesTarget = new TickDeltaCounter();
	protected TickDeltaCounter clientParticlesArm = new TickDeltaCounter();
	@Override
	public void onFrame(float tickDelta) {
		if (ClientGlobals.canSeeStands && (CrazyDMishealingPunchEffect.isDoingPunchWithEffect(this) || clTargetEntityRef != null)) {
			CrazyDMishealingPunchEffect.addParticlesOnFist(this, tickDelta, clientParticlesArm, HumanoidArm.RIGHT);
			
			if (clTargetEntityRef != null) {
				if (clTargetEntityArmorSlot != null) {
					double y0;
					double y1;
					switch (clTargetEntityArmorSlot) {
						case HEAD -> {
							y0 = 0.75;
							y1 = 1;
						}
						case CHEST -> {
							y0 = 0.375;
							y1 = 0.75;
						}
						case LEGS -> {
							y0 = 0.125;
							y1 = 0.375;
						}
						case FEET -> {
							y0 = 0;
							y1 = 0.125;
						}
						default -> {
							y0 = 0;
							y1 = 1;
						}
					}
					
					CrazyDMishealingPunchEffect.addParticlesOnLivingHeight(this, clTargetEntityRef, tickDelta, clientParticlesTarget, y0, y1);
				}
				else {
					CrazyDHealAbility.addParticlesAround(clTargetEntityRef);
				}
			}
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
