package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.OptionalInt;

import javax.annotation.Nonnull;

import com.github.standobyte.jojo.client.particle.CustomParticlesHelper;
import com.github.standobyte.jojo.entityattachment.syncheddata.DataParameter;
import com.github.standobyte.jojo.init.ModEntityTypes;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.util.functions.NBTUtil;
import com.github.standobyte.jojo.util.objects_mc.EntityResolver;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

public class CrazyDBrokenFixableEntity extends Entity implements IEntityWithComplexSpawn {
	protected static final DataParameter<OptionalInt> BEING_FIXED_FOR_DURATION = DataParameter.defineId(
			CrazyDBrokenFixableEntity.class, EntityDataSerializers.OPTIONAL_UNSIGNED_INT, OptionalInt.empty());
    
	protected FixableEntityType fixableType = FixableEntityType.EYE_OF_ENDER;
	protected ItemStack item = ItemStack.EMPTY;
	protected EntityResolver fixingStandUser = new EntityResolver();
	public int lifeTime;
	public int fixingTickCount;

	public CrazyDBrokenFixableEntity(EntityType<?> entityType, Level level) {
		super(entityType, level);
	}

	public CrazyDBrokenFixableEntity(FixableEntityType fixableType, Level level) {
		this(ModEntityTypes.CD_BROKEN_FIXABLE_ENTITY.get(), level);
		initFixableType(fixableType);
	}
	
	public enum FixableEntityType {
		EYE_OF_ENDER,
		FIREWORK_ROCKET/*,
		GHAST_FIREBALL,
		DRAGON_FIREBALL,
		SPLASH_POTION,
		LINGERING_POTION*/
		
		// (?) end crystal, ender pearl, wither skull, wind charge, small fireball, egg, snowball
	}
	
	public void initFixableType(FixableEntityType type) {
		if (type != null) {
			this.fixableType = type;
			this.lifeTime = switch (type) {
				case EYE_OF_ENDER -> 6000;
				case FIREWORK_ROCKET -> 24000;
			};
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
	
	public void initStandUser(LivingEntity standUser) {
		this.fixingStandUser.setEntity(standUser);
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
			++fixingTickCount;
		}
	}
	
	protected void onFinishedFixing() {
		Level level = level();
		if (!level.isClientSide()) {
			LivingEntity standUser = fixingStandUser.getEntityLiving(level);
			StandPower standPower = StandPower.get(standUser);
			int exp = 0;
			switch (fixableType) {
				case EYE_OF_ENDER -> {
					ItemStack eyeOfEnderItem = getItem();
					if (!eyeOfEnderItem.isEmpty()) {
						level.addFreshEntity(new ItemEntity(level, getX(), getY(), getZ(), eyeOfEnderItem));
						exp = 10;
					}
				}
				case FIREWORK_ROCKET -> {
					
				}
			}
			
			if (standPower != null && exp > 0) {
				standPower.addExp(exp);
			}
			
			discard();
		}
	}
	
	public void setStartedFixing(int ticks) {
		if (!level().isClientSide()) {
			entityData.set(BEING_FIXED_FOR_DURATION.param, OptionalInt.of(ticks));
		}
	}
	
	public boolean isBeingFixed() {
		return entityData.get(BEING_FIXED_FOR_DURATION.param).isPresent();
	}


	@Override
	protected void defineSynchedData(Builder builder) {
		BEING_FIXED_FOR_DURATION.define(builder);
	}

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
    	super.onSyncedDataUpdated(key);
    	Level level = level();
    	if (key == BEING_FIXED_FOR_DURATION.param) {
    		if (level.isClientSide()) {
    			OptionalInt setFixDuration = entityData.get(BEING_FIXED_FOR_DURATION.param);
    			boolean isBeingFixed = setFixDuration.isPresent();
    			if (isBeingFixed) {
    				int fixDuration = setFixDuration.getAsInt();
    				switch (fixableType) {
    					case EYE_OF_ENDER -> {
    						double x = this.getX();
    						double y = this.getY();
    						double z = this.getZ();

    						ItemStack item = getItem();
    						for (int i = 0; i < 16; i++) {
    							double xOffset = random.nextGaussian() * 1.2;
    							double yOffset = random.nextGaussian() * 1.6;
    							double zOffset = random.nextGaussian() * 1.2;
    							CustomParticlesHelper.addItemParticleNoGravity(item, 
    									x + xOffset, y + yOffset, z + zOffset, 
    									-xOffset / (fixDuration - 1), -yOffset / (fixDuration - 1), -zOffset / (fixDuration - 1), fixDuration);
    						}
    					}
    					case FIREWORK_ROCKET -> {
    						
    					}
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
	}

	@Override
	public void readSpawnData(RegistryFriendlyByteBuf additionalData) {
		initFixableType(additionalData.readEnum(FixableEntityType.class));
		tickCount = additionalData.readVarInt();
		fixingTickCount = additionalData.readVarInt();
		item = ItemStack.OPTIONAL_STREAM_CODEC.decode(additionalData);
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag compound) {
		NBTUtil.putEnum(compound, "FixableType", fixableType);
		fixingStandUser.saveNbt(compound, "StandUser");
		compound.putInt("Age", tickCount);
		NBTUtil.putOptionalInt(compound, "FixingDuration", entityData.get(BEING_FIXED_FOR_DURATION.param));
		compound.putInt("FixingAge", fixingTickCount);
        compound.put("Item", getItem().save(registryAccess()));
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag compound) {
		initFixableType(NBTUtil.getEnum(compound, "FixableType", FixableEntityType.class));
		fixingStandUser.loadNbt(compound, "StandUser");
		tickCount = compound.getInt("Age");
		entityData.set(BEING_FIXED_FOR_DURATION.param, NBTUtil.getOptionalInt(compound, "FixingDuration"));
		fixingTickCount = compound.getInt("FixingAge");
		item = ItemStack.parse(this.registryAccess(), compound.getCompound("Item")).orElse(ItemStack.EMPTY);
	}

}
