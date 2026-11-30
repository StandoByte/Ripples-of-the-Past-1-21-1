package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.OptionalInt;

import javax.annotation.Nonnull;

import com.github.standobyte.jojo.client.particle.CustomParticlesHelper;
import com.github.standobyte.jojo.customobjects.entity_projectile.ModdedProjectileEntity;
import com.github.standobyte.jojo.entityattachment.syncheddata.DataParameter;
import com.github.standobyte.jojo.init.ModEntityTypes;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil;
import com.github.standobyte.jojo.util.functions.MathUtil;
import com.github.standobyte.jojo.util.functions.NBTUtil;
import com.github.standobyte.jojo.util.objects_mc.EntityResolver;
import com.github.standobyte.jojo.util.objects_mc.EntityResolverSyncable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

public class CrazyDBrokenFixableEntity extends Entity implements IEntityWithComplexSpawn {
	protected static final DataParameter<Integer> STAND_USER_ID = EntityResolverSyncable.defineEntityIdStaticAccessor(CrazyDBrokenFixableEntity.class);
	protected static final DataParameter<OptionalInt> BEING_FIXED_FOR_DURATION = DataParameter.defineId(
			CrazyDBrokenFixableEntity.class, EntityDataSerializers.OPTIONAL_UNSIGNED_INT, OptionalInt.empty());
    
	protected FixableEntityType fixableType = FixableEntityType.EYE_OF_ENDER;
	protected ItemStack item = ItemStack.EMPTY;
	protected final EntityResolverSyncable fixingStandUser;
	public final EntityResolver lingeringCloudEntity = new EntityResolver();
	public int lifeTime;
	public int fixingTickCount;

	public CrazyDBrokenFixableEntity(EntityType<?> entityType, Level level) {
		super(entityType, level);
		fixingStandUser = new EntityResolverSyncable(entityData, STAND_USER_ID.param);
	}

	public CrazyDBrokenFixableEntity(FixableEntityType fixableType, Level level) {
		this(ModEntityTypes.CD_BROKEN_FIXABLE_ENTITY.get(), level);
		initFixableType(fixableType);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		STAND_USER_ID.define(builder);
		BEING_FIXED_FOR_DURATION.define(builder);
	}
	
	public enum FixableEntityType {
		EYE_OF_ENDER,
		FIREWORK_ROCKET,
		GHAST_FIREBALL,
		DRAGON_FIREBALL/*,
		SPLASH_POTION,
		LINGERING_POTION*/
		
		// (?) end crystal, ender pearl, wither skull, wind charge, small fireball, egg, snowball
	}
	
	public void initFixableType(FixableEntityType type) {
		if (type != null) {
			this.fixableType = type;
			this.lifeTime = 6000;
		}
	}
	
	@Nonnull
	public FixableEntityType getFixableType() {
		return fixableType;
	}
	
	public void initItem(ItemStack item) {
		this.item = item;
	}
	
	public ItemStack getItem() {
		return item;
	}
	
	
	@Override
	public void tick() {
		super.tick();
		Level level = level();
		OptionalInt beingFixedForTime = entityData.get(BEING_FIXED_FOR_DURATION.param);
		boolean isBeingFixed = beingFixedForTime.isPresent();
		if (!isBeingFixed) {
			if (tickCount >= lifeTime) {
				if (!level.isClientSide()) {
					discard();
				}
				return;
			}
		}
		else {
			int fixDuration = beingFixedForTime.getAsInt();
			if (fixingTickCount >= fixDuration) {
				onFinishedFixing();
				return;
			}
			if (level.isClientSide()) {
				if (tickCount % 3 == 0) {
					CrazyDHealAbility.addParticlesAround(this);
				}
			}
			
			/* the motion needs to be handled in the entity tick itself;
			 * if we put it to the stand action itself, the motion will be jittery in case the stand entity ticks before this
			 */
			LivingEntity fixingStandUser = this.fixingStandUser.getEntityLiving(level);
			LivingEntity fixingStand = StandUtil.getSummonedStand(fixingStandUser);
			if (fixingStandUser != null) {
				switch (this.getFixableType()) {
					case FIREWORK_ROCKET -> {
						if (fixingStand != null) {
							Vec3 eyePos = fixingStand.getEyePosition();
							Vec3 offset = fixingStand.calculateViewVector(0, fixingStand.getYRot()).scale(this.getBbWidth() + 1.5);
							Vec3 moveTowardsPos = eyePos.add(offset);
							Vec3 moveTo = MathUtil.moveTowards(this.position(), moveTowardsPos, 0.25);
							this.setPos(moveTo.x, moveTo.y, moveTo.z);
						}
					}
					default -> {}
				}
			}
			
			++fixingTickCount;
		}
	}
	
	protected void onFinishedFixing() {
		Level level = level();
		if (!level.isClientSide()) {
			LivingEntity standUser = fixingStandUser.getEntityLiving(level);
			StandPower standPower = StandPower.get(standUser);
			int exp = 0;
			ItemStack item = getItem();
			switch (fixableType) {
				case EYE_OF_ENDER -> {
					if (!item.isEmpty()) {
						level.addFreshEntity(new ItemEntity(level, getX(), getY(), getZ(), item));
						exp = 10;
					}
				}
				case FIREWORK_ROCKET -> {
					if (!item.isEmpty()) {
						FireworkRocketEntity firework = new FireworkRocketEntity(level, 
								item, standUser, getX(), getY(), getZ(), true);
						shoot(firework, standUser, 1.6f);
						level.addFreshEntity(firework);
						exp = 10;
					}
				}
				case GHAST_FIREBALL -> {
					if (!item.isEmpty()) {
						LargeFireball largefireball = new LargeFireball(level, standUser, standUser.getLookAngle(), 1);
						largefireball.setPos(getX(), getY(), getZ());
						level.addFreshEntity(largefireball);
					}
				}
				case DRAGON_FIREBALL -> {
					if (!item.isEmpty()) {
						DragonFireball dragonfireball = new DragonFireball(level, standUser, standUser.getLookAngle());
						dragonfireball.moveTo(getX(), getY(), getZ(), 0, 0);
						level.addFreshEntity(dragonfireball);
						exp = 10;
					}
				}
			}
			
			if (standPower != null && exp > 0) {
				standPower.addExp(exp);
			}
			
			discard();
		}
	}
	
	public void shoot(Projectile fixedProjectile, LivingEntity standUser, float velocity) {
		LivingEntity aimingEntity = StandUtil.getStandIfManuallyControlled(standUser);
		if (aimingEntity != null) {
			Vec2 rotation = CrazyDBrokenFixableEntityFixAbility.shootRotations(this, aimingEntity, 1);
			float xRot = rotation.x;
			float yRot = rotation.y;
			ModdedProjectileEntity.shootFromRotation(fixedProjectile, null, xRot, yRot, 1.6f, 0);
		}
	}
	
	public void setStartedFixing(int ticks, LivingEntity standUser) {
		Level level = level();
		if (!level.isClientSide()) {
			fixingStandUser.setEntity(standUser);
			entityData.set(BEING_FIXED_FOR_DURATION.param, OptionalInt.of(ticks));
			switch (fixableType) {
				case DRAGON_FIREBALL -> {
					if (lingeringCloudEntity.getEntity(level) instanceof AreaEffectCloud cloud) {
						cloud.setRadiusPerTick(-cloud.getRadius() / ticks);
					}
				}
				case GHAST_FIREBALL -> {
					// TODO fix the explosion consequences
				}
				case EYE_OF_ENDER, FIREWORK_ROCKET -> {}
			}
		}
	}
	
	public boolean isBeingFixed() {
		return entityData.get(BEING_FIXED_FOR_DURATION.param).isPresent();
	}


    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
    	super.onSyncedDataUpdated(key);
    	Level level = level();
    	
    	if (fixingStandUser.onSynchedDataUpdated(key)) {}
    	else if (key == BEING_FIXED_FOR_DURATION.param) {
    		if (level.isClientSide()) {
    			OptionalInt setFixDuration = entityData.get(BEING_FIXED_FOR_DURATION.param);
    			boolean isBeingFixed = setFixDuration.isPresent();
    			if (isBeingFixed) {
    				int fixDuration = setFixDuration.getAsInt();
    				Vec3 particlesPos = position();
					ItemStack item = getItem();
					double speedMult = 1.0 / (fixDuration - 1);
					for (int i = 0; i < 16; i++) {
						double xOffset = random.nextGaussian() * 1.2;
						double yOffset = random.nextGaussian() * 1.6;
						double zOffset = random.nextGaussian() * 1.2;
						Object particle = CustomParticlesHelper.addItemParticleNoGravity(item, 
								particlesPos.x + xOffset, particlesPos.y + yOffset, particlesPos.z + zOffset, 
								-xOffset * speedMult, -yOffset * speedMult, -zOffset * speedMult, fixDuration);
						CustomParticlesHelper.tieToEntity(particle, this);
					}
    			}
    		}
    	}
    }

	@Override
	public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
		buffer.writeEnum(fixableType);
		buffer.writeVarInt(tickCount);
		buffer.writeVarInt(fixingTickCount);
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, item);
		fixingStandUser.writeNetwork(buffer);
	}

	@Override
	public void readSpawnData(RegistryFriendlyByteBuf additionalData) {
		initFixableType(additionalData.readEnum(FixableEntityType.class));
		tickCount = additionalData.readVarInt();
		fixingTickCount = additionalData.readVarInt();
		item = ItemStack.OPTIONAL_STREAM_CODEC.decode(additionalData);
		fixingStandUser.readNetwork(additionalData);
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag compound) {
		NBTUtil.putEnum(compound, "FixableType", fixableType);
		fixingStandUser.saveNbt(compound, "StandUser");
		lingeringCloudEntity.saveNbt(compound, "Cloud");
		compound.putInt("Age", tickCount);
		NBTUtil.putOptionalInt(compound, "FixingDuration", entityData.get(BEING_FIXED_FOR_DURATION.param));
		compound.putInt("FixingAge", fixingTickCount);
        compound.put("Item", getItem().save(registryAccess()));
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag compound) {
		initFixableType(NBTUtil.getEnum(compound, "FixableType", FixableEntityType.class));
		fixingStandUser.loadNbt(compound, "StandUser");
		lingeringCloudEntity.loadNbt(compound, "Cloud");
		tickCount = compound.getInt("Age");
		entityData.set(BEING_FIXED_FOR_DURATION.param, NBTUtil.getOptionalInt(compound, "FixingDuration"));
		fixingTickCount = compound.getInt("FixingAge");
		item = ItemStack.parse(this.registryAccess(), compound.getCompound("Item")).orElse(ItemStack.EMPTY);
	}

}
