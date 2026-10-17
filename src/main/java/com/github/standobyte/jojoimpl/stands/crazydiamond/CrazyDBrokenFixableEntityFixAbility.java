package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.ModMarkers;
import com.github.standobyte.jojo.client.input.AbilityInputState;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.powersystem.Power;
import com.github.standobyte.jojo.powersystem.PowerClass;
import com.github.standobyte.jojo.powersystem.ability.Ability;
import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.AbilityType;
import com.github.standobyte.jojo.powersystem.ability.condition.AvailableAbilities;
import com.github.standobyte.jojo.powersystem.ability.condition.ConditionCheck;
import com.github.standobyte.jojo.powersystem.entityaction.ActionAnimIdentifier;
import com.github.standobyte.jojo.powersystem.entityaction.ActionPhase;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.entityaction.type.EntityActionType;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntityAbility;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandOffsetFromUser;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.util.functions.MathUtil;
import com.github.standobyte.jojo.util.functions_network.NetworkUtil;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityBarrageAbility;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class CrazyDBrokenFixableEntityFixAbility extends StandEntityAbility {
	
	public CrazyDBrokenFixableEntityFixAbility(AbilityType<?> abilityType, AbilityId abilityId) {
		super(abilityType, abilityId, FixingItem::new);
		setDefaultPhaseLength(ActionPhase.PERFORM, 15);
		setDefaultPhaseLength(ActionPhase.RECOVERY, StandEntityBarrageAbility.RECOVERY_LENGTH);
		anim = ActionAnimIdentifier.getOrCreate("barrage");
	}
	
	@Override
	public Ability replaceWithSubAbility(Power<?> context, AvailableAbilities abilities) {
		StandPower standPower = PowerClass.STAND.cast(context);
		if (standPower != null) {
			LivingEntity user = context.getUser();
			if (user.level().isClientSide()) {
				boolean aimingAtFixableEntity = clGetAimedAtCached().findAny().isPresent();
				if (aimingAtFixableEntity) {
					abilities.replaceOtherAbilityWith(standPower, "heal", this);
				}
			}
		}
		
		return this;
	}
	
	@Override
	public AbilityInputState cl_abilityInputState(Power<?> context) {
		AbilityInputState state = super.cl_abilityInputState(context);
		state.setFlag(AbilityInputState.CLIENT_SIDE_SUB_ABILITY_REPLACEMENT, true);
		return state;
	}
	
	@Override
	public void writeExtraInput(FriendlyByteBuf serverboundBuf, LivingEntity user, boolean isClientPlayer) {
		if (isClientPlayer) {
			Stream<CrazyDBrokenFixableEntity> aimedAt = clGetAimedAtCached();
			int[] ids = aimedAt.mapToInt(Entity::getId).toArray();
			NetworkUtil.writeIntArray(serverboundBuf, ids);
		}
	}
	
	@Override
	public void renderAbilityIcon(Power<?> context, GuiGraphics guiGraphics, TextureAtlasSprite sprite, float x, float y, int color) {
		CrazyDBrokenFixableEntity entity = clGetAimedAtCached()
				.findFirst().orElse(null);
		if (entity != null) {
			ItemStack item = entity.getItem();
			PoseStack pose = guiGraphics.pose();
			pose.pushPose();
			pose.translate(0, 0, -148);
			guiGraphics.renderItem(item, (int) x, (int) y, entity.getId());
			pose.popPose();
			RenderSystem.enableBlend();
		}
		super.renderAbilityIcon(context, guiGraphics, sprite, x, y, color);
	}
	
	
	public static List<CrazyDBrokenFixableEntity> getEntitiesAround(LivingEntity aimingEntity) {
		Vec3 eyePos = aimingEntity.getEyePosition();
		AABB area = new AABB(
				eyePos.x - 32, eyePos.y - 64, eyePos.z - 32,
				eyePos.x + 32, eyePos.y + 64, eyePos.z + 32);
		return aimingEntity.level().getEntitiesOfClass(CrazyDBrokenFixableEntity.class, 
				area, entity -> !entity.isBeingFixed());
	}
	
	public static Stream<CrazyDBrokenFixableEntity> pickAimedAt(LivingEntity aimingEntity, Stream<CrazyDBrokenFixableEntity> entities) {
		Vec3 eyePos = aimingEntity.getEyePosition();
		Vec3 lookVec = aimingEntity.getLookAngle();
		return entities
				.filter(entity -> {
					if (entity.isBeingFixed()) return false;
					Vec3 vecToEntity = entity.position().subtract(eyePos);
					return vecToEntity.lengthSqr() <= 64 /* TODO reduce the range? */ && vecToEntity.normalize().dot(lookVec) >= 0.5;
				})
				.min(Comparator.comparingDouble(e -> e.position().subtract(eyePos).lengthSqr()))
				.stream();
	}
	
	public static Vec2 shootRotations(Entity fixableProjectileEntity, LivingEntity aimingEntity, float partialTick) {
		float xRot = partialTick == 1 ? aimingEntity.getXRot() : Mth.lerp(partialTick, aimingEntity.xRotO, aimingEntity.getXRot());
		float yRot = partialTick == 1 ? aimingEntity.getYRot() : Mth.rotLerp(partialTick, aimingEntity.yRotO, aimingEntity.getYRot());
		
		return new Vec2(xRot, yRot);
	}
	
	
	public static Stream<CrazyDBrokenFixableEntity> clGetAimedAtCached() {
		return ModMarkers.crazyDBrokenFixableEntityMarker.aimedAt.stream();
	}
	

	@Override
	public ConditionCheck checkSpecificConditions(Power<?> power) {
		return super.checkSpecificConditions(power);
	}
	
	@Override
	public void initActionFromConfig(EntityActionInstance action, Level level, 
			LivingEntity powerUser, LivingEntity performer) {
		super.initActionFromConfig(action, level, powerUser, performer);
		if (!level.isClientSide() && performer instanceof StandEntity stand) {
			action.phasesLength.put(ActionPhase.PERFORM, Math.max(Mth.ceil(
					-CrazyDHealAbility.crazyDRestorationSpeed(stand) * 30) + 45 // 15 on the default speed
					, 1));
		}
	}

	public static class FixingItem extends EntityActionInstance {
		protected int[] entitiesToFixIds;
		protected List<CrazyDBrokenFixableEntity> entitiesFixing = new ArrayList<>();
		protected Vec3 closestFixableEntityPos;

		public FixingItem(EntityActionType ability) {
			super(ability);
		}

		// receiving user client's input on server
		@Override
		public void extraClientInput(FriendlyByteBuf input) {
			entitiesToFixIds = NetworkUtil.readIntArray(input);
		}
		
		// sending from server to all clients tracking the stand
		// (yes, back to the user too, the method above only runs on server)
		@Override
		public void toBuf(FriendlyByteBuf buf) {
			NetworkUtil.writeIntArray(buf, entitiesToFixIds);
		}

		@Override
		public void fromBuf(FriendlyByteBuf buf) {
			entitiesToFixIds = NetworkUtil.readIntArray(buf);
		}

		@Override
		public void onActionSet(EntityActionInstance prevAction) {
			Level level = level();
			
			for (int id : entitiesToFixIds) {
				Entity entity = level.getEntity(id);
				if (entity instanceof CrazyDBrokenFixableEntity fixableEntity) {
					entitiesFixing.add(fixableEntity);
				}
			}
			
			if (!level.isClientSide()) {
				int ticks = (int) phasesLength.getFloat(ActionPhase.PERFORM);
				Vec3 standPos = performer.getEyePosition();
				CrazyDBrokenFixableEntity closestEntity = null;
				double closestEntityDistSqr = 0;
				for (CrazyDBrokenFixableEntity fixableEntity : entitiesFixing) {
					fixableEntity.setStartedFixing(ticks, getPowerUser());
					double distSqr = fixableEntity.distanceToSqr(standPos);
					if (closestEntity == null || distSqr < closestEntityDistSqr) {
						closestEntity = fixableEntity;
						closestEntityDistSqr = distSqr;
					}
				}
				
				if (closestEntity != null) {
					standRotationTarget = new ActionTarget(closestEntity);
				}
			}
			else {
				if (standRotationTarget != null) {
					standRotationTarget.resolveEntityId(level);
				}
			}
			
			setStandOffset(0, 1.5, StandOffsetFromUser.Rotations.HEAD_XY, true);
			if (performer instanceof StandEntity stand) {
				if (level.isClientSide()) {
					if (!stand.isArmsOnlyMode() && ClientGlobals.canHearStands) {
						ClientsideSoundsHelper.playNonVanillaClassSound(new EntityStoppableSoundInstance(ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.STAND_BARRAGE_CRY.get(), stand), 
								stand.getSoundSource(), 1, 1, stand, level.random.nextLong(), 
								() -> this.isOver() || this.phase == ActionPhase.RECOVERY));
					}
				}
			}
		}
		
		@Override
		public void actionPerformStart() {
			Level level = level();
			if (level.isClientSide() && ClientGlobals.canHearStands && performer instanceof StandEntity stand) {
				level.playLocalSound(stand.getX(), stand.getEyeY(), stand.getZ(), ClientsideSoundsHelper.withStandSkin(
						ModSoundEvents.CRAZY_DIAMOND_FIX_STARTED.get(), stand), 
						stand.getSoundSource(), 1, 1, false);
			}
		}

		@Override
		public void actionTick() {
			if (phase == ActionPhase.PERFORM) {
				Level level = level();
				
				for (CrazyDBrokenFixableEntity entity : entitiesFixing) {
					switch (entity.getFixableType()) {
						case FIREWORK_ROCKET -> {
							Vec3 eyePos = performer.getEyePosition();
							Vec3 offset = performer.calculateViewVector(0, performer.getYRot()).scale(entity.getBbWidth() + 0.5);
							Vec3 moveTowardsPos = eyePos.add(offset);
							Vec3 moveTo = MathUtil.moveTowards(entity.position(), moveTowardsPos, 0.25);
							entity.setPos(moveTo.x, moveTo.y, moveTo.z);
						}
						default -> {}
					}
				}
				
				if (performer instanceof StandEntity stand) {
					if (level.isClientSide() && ClientGlobals.canHearStands
							&& curPhaseTick % StandEntityBarrageAbility.HIT_SOUNDS_INTERVAL == 0) {
						level.playLocalSound(stand.getX(), stand.getEyeY(), stand.getZ(), ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.STAND_PUNCH_BARRAGE.get(), stand), 
								stand.getSoundSource(), 1, 1, false);
					}
				}
			}
		}
		
	}

}
