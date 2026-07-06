package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.ClientProxy;
import com.github.standobyte.jojo.client.particle.CustomParticlesHelper;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.customobjects.DamageSourceModified;
import com.github.standobyte.jojo.customobjects.EntityWithStandSkin;
import com.github.standobyte.jojo.init.ModEntityTypes;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.init.power.ModStandAbilities;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.effect.UserStandEffects;
import com.github.standobyte.jojo.util.functions.AttributeUtil;
import com.github.standobyte.jojo.util.functions.NBTUtil;
import com.github.standobyte.jojo.util.functions_network.NetworkUtil;
import com.github.standobyte.jojo.util.objects_mc.EntityResolver;
import com.github.standobyte.jojo.util.objects_mc.TimerQueue;
import com.github.standobyte.jojo.util.reflection.CommonReflection;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.PrevBlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = JojoMod.MOD_ID)
public class CrazyDAngeloRockEntity extends Entity implements IEntityWithComplexSpawn, EntityWithStandSkin {
	protected static final EntityDataAccessor<Optional<BlockPos>> DATA_ATTACH_POS_ID = SynchedEntityData.defineId(CrazyDAngeloRockEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
	protected static final EntityDataAccessor<Boolean> CREATION_COMPLETE = SynchedEntityData.defineId(CrazyDAngeloRockEntity.class, EntityDataSerializers.BOOLEAN);
	protected static final EntityDataAccessor<Float> DAMAGE = SynchedEntityData.defineId(CrazyDAngeloRockEntity.class, EntityDataSerializers.FLOAT);
	public static final float MAX_DAMAGE = 40;
	private static final int CREATION_ANIM_LEN = 40;
	public int creationAnimTicks;
	private Map<BlockPos, PrevBlockInfo> angeloRockBlocks = new HashMap<>();
	private List<ItemStack> itemDrops = new ArrayList<>();
	private boolean startedSound;
	private EntityResolver angeloEntity = new EntityResolver();
	public boolean targetSurvived = true;
	public boolean keepMobInside;
	/* have to keep the entity object because otherwise the drops will not work fully correctly
	 * with the loot table fortune thingy, LivingDropsEvent, etc.
	 */
	private Mob mob;
	private boolean useMobHurtSound;
	private TimerQueue responseSoundTimer = new TimerQueue(false);


	public CrazyDAngeloRockEntity(EntityType<?> pType, Level pLevel) {
		super(pType, pLevel);
	}

	public static CrazyDAngeloRockEntity turnIntoRock(Level level, Entity entity, Vec3 rockPos, float yRot, StandPower userPower, 
			PrevBlockInfo... angeloRockBlocks) {
		if (level.isClientSide()) {
			return null;
		}

		CrazyDAngeloRockEntity angeloRock = new CrazyDAngeloRockEntity(ModEntityTypes.CD_ANGELO_ROCK.get(), level);
		angeloRock.setYRot(yRot);
		angeloRock.setPos(rockPos.x, rockPos.y, rockPos.z);
		if (userPower != null) {
			angeloRock.setStandSkinIdFrom(userPower);
		}

		angeloRock.creationAnimTicks = CREATION_ANIM_LEN;
		if (entity instanceof LivingEntity) {
			angeloRock.angeloEntity.setEntity(entity);
		}

		if (angeloRockBlocks != null) {
			for (PrevBlockInfo block : angeloRockBlocks) {
				if (block != null) {
					angeloRock.angeloRockBlocks.put(block.pos, block);
				}
			}
		}

		level.addFreshEntity(angeloRock);
		return angeloRock;
	}

	public void setBlockDrops(List<ItemStack> itemDrops) {
		this.itemDrops = itemDrops;
	}

	@Override
	public InteractionResult interact(Player pPlayer, InteractionHand pHand) {
		if (!isFullyFormed()) {
			return InteractionResult.FAIL;
		}
		if (level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		else {
			if (mob != null) {
				mob.setPos(getX(), getY(), getZ());
			}
			// XXX Josuke/Koichi set voiceline
//			SoundEvent voiceline = IStandPower.getStandPowerOptional(pPlayer).resolve().map(power -> {
//				StandType<?> stand = power.getType();
//				if (stand == ModStands.CRAZY_DIAMOND.getStandType()) {
//					return ModSoundEvents.JOSUKE_YO_ANGELO.get();
//				}
//				if (stand != null && stand.getRegistryName().getPath().contains("echoes")) {
//					return ModSoundEvents.KOICHI_YO_ANGELO.get();
//				}
//				return null;
//			}).orElse(null);
//			if (voiceline != null && JojoModUtil.sayVoiceLine(pPlayer, voiceline, null, 1, 1, 0, true)) {
//				responseSoundTimer.add(30);
//			}
//			else {
				playMobResponseSound();
//			}
			return InteractionResult.CONSUME;
		}
	}

	public void playMobResponseSound() {
		if (mob != null) {
			if (useMobHurtSound) {
				CommonReflection.playHurtSound(mob, level().damageSources().generic());
			}
			else {
				mob.playAmbientSound();
			}
		}
	}

	private void tickResponseTimers() {
		if (!level().isClientSide()) {
			responseSoundTimer.tick(this::playMobResponseSound);
		}
	}


	@Override
	public boolean hurt(DamageSource dmgSource, float dmgAmount) {
		Level level = level();
		if (level.isClientSide()) return false;

		if ("player".equals(dmgSource.getMsgId()) && dmgSource.getEntity() instanceof LivingEntity attacker) {
			Player attackerPlayer = attacker instanceof Player player ? player : null;
			boolean creative = attackerPlayer != null && attackerPlayer.getAbilities().instabuild;
			if (creative) {
				dropMode = DropMode.NONE;

				lastAttack = dmgSource;
				cancelPlayerHitSound = true;

				breakRock();
				return true;
			}

			ItemStack item = attacker.getMainHandItem();
			if (!item.isEmpty() && item.getItem() instanceof PickaxeItem) {
				Collection<BlockState> blocks = new ArrayList<>();
				blocks.add(getLowerBlock());
				blocks.add(getUpperBlock());
				dmgAmount = (float) blocks.stream().mapToDouble(item::getDestroySpeed).average().getAsDouble();
				dmgAmount += AttributeUtil.getValueOrDefault(attacker, Attributes.MINING_EFFICIENCY);
				
				if (blocks.stream().noneMatch(block -> !block.requiresCorrectToolForDrops() || item.isCorrectToolForDrops(block))) {
					dmgAmount *= 0.3f;
				}

				dmgAmount = Math.max(dmgAmount, 1);
				BlockState randomBlock = blocks.stream().skip(random.nextInt(blocks.size())).findFirst().get();
				SoundType blockSound = randomBlock.getSoundType();
				level.playSound(null, getX(), getY(0.5), getZ(), blockSound.getHitSound(), 
						getSoundSource(), (blockSound.getVolume() + 1.0F) / 8.0F, blockSound.getPitch() * 0.5F);

				// XXX angelo rock silk touch
				//if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, item) > 0) {
				//	dropMode = DropMode.SILK_TOUCH;
				//}

				lastAttack = dmgSource;
				cancelPlayerHitSound = true;

				if (mob != null && attackerPlayer != null) {
					mob.setLastHurtByPlayer(attackerPlayer);
				}
				entityData.set(DAMAGE, entityData.get(DAMAGE) + dmgAmount);
				if (!creative && isBroken()) {
					item.hurtAndBreak(1, (ServerLevel) level, 
							attacker instanceof ServerPlayer player ? player : null, 
							_item -> {});
				}

				return true;
			}
		}

		return false;
	}

	public void breakRock() {
		if (!level().isClientSide()) {
			entityData.set(DAMAGE, Float.MAX_VALUE);
		}
	}

	private void onDamageApplied() {
		if (isBroken()) {
			doBreakRock();
		}
	}

	private boolean isBroken() {
		return entityData.get(DAMAGE) >= MAX_DAMAGE;
	}

	private DamageSource lastAttack;
	private DropMode dropMode = DropMode.BLOCKS;

	private enum DropMode {
		BLOCKS,
		NONE,
		SILK_TOUCH
	}

	private void doBreakRock() {
		Level level = level();
		if (!level.isClientSide()) {
			ServerLevel serverLevel = (ServerLevel) level;
			if (!level.getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
				dropMode = DropMode.NONE;
			}
			angeloRockBlocks.values().forEach(block -> {
				CrazyDRestoreTerrainAbility.rememberBrokenBlock(level, block.pos, block.state, Optional.empty(), block.drops);
			});
			Vec3 pos = position();
			// XXX angelo rock silk touch
			if (dropMode == DropMode.SILK_TOUCH) {

			}
			else {
				if (dropMode == DropMode.BLOCKS) {
					for (ItemStack item : itemDrops) {
						ItemEntity itemEntity = new ItemEntity(level, pos.x + 0.5, pos.y, pos.z + 0.5, item);
						itemEntity.setDefaultPickUpDelay();
						if (captureDrops() != null) {
							captureDrops().add(itemEntity);
						}
						else {
							level.addFreshEntity(itemEntity);
						}
					}
				}

				if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT) && mob != null && mob.removalReason != null && lastAttack != null) {
					mob.setPos(getX(), getY(), getZ());
					attackerFortune = mob.getKillCredit();
					CommonReflection.dropAllDeathLoot(mob, serverLevel, lastAttack);
					attackerFortune = null;
				}
			}

			if (angeloRockBlocks != null) {
				for (var blockEntry : angeloRockBlocks.entrySet()) {
					BlockPos blockPos = blockEntry.getKey();
					BlockState block = blockEntry.getValue().state;
					if (block != null) {
						serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block),
								blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5, 
								64, 0.25, 0.25, 0.25, 0.05);
					}
				}
			}

			remove(RemovalReason.DISCARDED);
		}
		else {
			clBreakBlockVisuals(getUpperBlock(), blockPosition());
			clBreakBlockVisuals(getLowerBlock(), blockPosition().above());
		}
	}

	private void clBreakBlockVisuals(BlockState blockState, BlockPos blockPos) {
		CustomParticlesHelper.addBlockBreakParticles(blockPos, blockState);
		SoundType soundType = blockState.getSoundType();
		SoundEvent sound = soundType.getBreakSound();
		level().playLocalSound(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5,
				sound, getSoundSource(), (soundType.getVolume() + 1.0F) / 2.0F, soundType.getPitch() * 0.8F, false);
	}

	public float getDamageRatio() {
		return entityData.get(DAMAGE) / MAX_DAMAGE;
	}


	public static boolean cancelPlayerHitSound = false;
	public static LivingEntity attackerFortune;


	@Override
	public boolean canBeCollidedWith() {
		return isAlive();
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_ATTACH_POS_ID, Optional.empty());
		builder.define(CREATION_COMPLETE, false);
		builder.define(DAMAGE, 0f);
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag pCompound) {
		Level level = level();
		BlockPos blockpos = this.getAttachPosition();
		if (blockpos != null) {
			pCompound.putInt("APX", blockpos.getX());
			pCompound.putInt("APY", blockpos.getY());
			pCompound.putInt("APZ", blockpos.getZ());
		}
		pCompound.putBoolean("Created", entityData.get(CREATION_COMPLETE));
		pCompound.putInt("CreationAnim", creationAnimTicks);
		pCompound.putFloat("RockDamage", entityData.get(DAMAGE));
		pCompound.putBoolean("TurnTarget", !targetSurvived);

		if (!angeloRockBlocks.isEmpty()) {
			ListTag blocksNbt = new ListTag();
			for (PrevBlockInfo block : angeloRockBlocks.values()) {
				blocksNbt.add(block.toNBT(level.registryAccess(), true));
			}
			pCompound.put("RockBlocks", blocksNbt);
		}

		if (!itemDrops.isEmpty()) {
			ListTag blockDropsNbt = new ListTag();
			for (ItemStack item : itemDrops) {
				if (!item.isEmpty()) {
					blockDropsNbt.add(item.save(level.registryAccess()));
				}
			}
			pCompound.put("BlockDrops", blockDropsNbt);
		}

		pCompound.putBoolean("KeepMob", keepMobInside);
		if (mob != null) {
			String s = mob.getEncodeId();
			if (s != null) {
				CompoundTag mobNBT = new CompoundTag();
				mobNBT.putString("id", s);
				mob.saveWithoutId(mobNBT);
				mobNBT.remove("Passengers");
				pCompound.put("AngeloMob", mobNBT);
				pCompound.putBoolean("NoAmbient", useMobHurtSound);
			}
		}

		NBTUtil.put(pCompound, "StandSkin", standSkin, StandSkinPath.CODEC);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag pCompound) {
		Level level = level();
		
		if (pCompound.contains("APX")) {
			int i = pCompound.getInt("APX");
			int j = pCompound.getInt("APY");
			int k = pCompound.getInt("APZ");
			this.entityData.set(DATA_ATTACH_POS_ID, Optional.of(new BlockPos(i, j, k)));
		} else {
			this.entityData.set(DATA_ATTACH_POS_ID, Optional.empty());
		}
		entityData.set(CREATION_COMPLETE, pCompound.getBoolean("Created"));
		this.creationAnimTicks = pCompound.getInt("CreationAnim");
		entityData.set(DAMAGE, pCompound.getFloat("RockDamage"));
		targetSurvived = !pCompound.getBoolean("TurnTarget");

		NBTUtil.getElementOptional(pCompound, "RockBlocks", ListTag.class).ifPresent(blocksNbt -> {
			if (blocksNbt.getElementType() != Tag.TAG_COMPOUND) return;
			blocksNbt.forEach(blockNbt -> {
				PrevBlockInfo block = PrevBlockInfo.fromNBT((CompoundTag) blockNbt, level.registryAccess(), true);
				if (block != null) {
					angeloRockBlocks.put(block.pos, block);
				}
			});
		});

		itemDrops.clear();
		pCompound.getList("BlockDrops", Tag.TAG_COMPOUND).forEach(itemNbt -> {
			ItemStack item = ItemStack.parseOptional(level.registryAccess(), (CompoundTag) itemNbt);
			if (!item.isEmpty()) {
				itemDrops.add(item);
			}
		});

		keepMobInside = pCompound.getBoolean("KeepMob");
		Entity mobEntity = NBTUtil.getCompoundOptional(pCompound, "AngeloMob").flatMap(mobNBT -> {
			try {
				return EntityType.create(mobNBT, level);
			} catch (RuntimeException e) {
				return Optional.empty();
			}
		}).orElse(null);
		this.mob = mobEntity instanceof Mob mob ? mob : null;
		if (mob != null) {
			mob.removalReason = RemovalReason.DISCARDED;
		}
		this.useMobHurtSound = pCompound.getBoolean("NoAmbient");

		standSkin = NBTUtil.getOptional(pCompound, "StandSkin", StandSkinPath.CODEC).orElse(null);
	}

	@Override
	public void tick() {
		super.tick();
		cancelPlayerHitSound = false;
		Level level = level();

		if (!level.isClientSide()) {
			tickResponseTimers();
		}

		if (creationAnimTicks > 0) {
			if (level.isClientSide()) {
				if (ClientGlobals.canSeeStands) {
					CrazyDHealAbility.addParticlesAround(this);
				}
				if (ClientGlobals.canHearStands && !this.isSilent()) {
					if (!startedSound) {
						level.playSound(ClientProxy.getClientPlayer(), getX(), getY(), getZ(), ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.CRAZY_DIAMOND_FIX_STARTED.get(), this), 
								getSoundSource(), 1, 1);
						
						// FIXME (angelo rock) loop sound doesn't seem to play
						ClientsideSoundsHelper.playNonVanillaClassSound(new EntityStoppableSoundInstance(ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.CRAZY_DIAMOND_FIX_LOOP.get(), this), 
								this.getSoundSource(), 1, 1, true, this, level.random.nextLong(), 
								() -> this.creationAnimTicks > 0));
						startedSound = true;
					}
					if (creationAnimTicks == 1) {
						level.playSound(ClientProxy.getClientPlayer(), getX(), getY(), getZ(), ClientsideSoundsHelper.withStandSkin(
								ModSoundEvents.CRAZY_DIAMOND_FIX_ENDED.get(), this), 
								getSoundSource(), 1, 1);
					}
				}
			}
			--creationAnimTicks;
		}

		LivingEntity angeloEntity = this.angeloEntity.getEntityLiving(level);
		if (angeloEntity != null && !entityData.get(CREATION_COMPLETE)) {
			angeloEntity.hurtTime = 0;
			angeloEntity.deathTime = 0;
			angeloEntity.walkAnimation.position = 0;
			angeloEntity.walkAnimation.speed = 0;
			angeloEntity.walkAnimation.speedOld = 0;
//			StatusEffectUtil.give(angeloEntity, ModStatusEffects.IMMOBILIZE, 10, 0);
			setPosAndOldPos(angeloEntity, getX(), getY(), getZ());
			angeloEntity.setPose(Pose.STANDING);
			DamageSource dmgSource = level.damageSources().inWall();
			((DamageSourceModified) dmgSource).jojo_ripples$verticalKnockback(0, ANGELO_ROCK_DMG_MARKER);
			angeloEntity.hurt(dmgSource, 2);
			if (creationAnimTicks <= 0) {
				if (!level.isClientSide()) {
					if (targetSurvived) {
						breakRock();
						this.remove(RemovalReason.DISCARDED);
						return;
					}
					else {
						// FIXME player angelo rock possession
						//if (angeloEntity instanceof IPlayerPossess) {
						//	angeloEntity.removeAllEffects();
						//	((IPlayerPossess) angeloEntity).jojoPossessEntity(this, false, null);
						//}
						//else {
							angeloEntity.remove(RemovalReason.DISCARDED);
							if (keepMobInside && angeloEntity instanceof Mob mob) {
								this.mob = mob;
								useMobHurtSound = CommonReflection.getAmbientSound(mob) == null;
							}
						//}
					}
				}
				entityData.set(CREATION_COMPLETE, true);
				this.angeloEntity.setEntity(null);
			}
		}

		BlockPos attachPos = getAttachPosition();
		if (attachPos == null && !level.isClientSide) {
			attachPos = this.blockPosition();
			this.entityData.set(DATA_ATTACH_POS_ID, Optional.of(attachPos));
		}

		if (this.isPassenger()) {
			attachPos = null;
			setYRot(getVehicle().getYRot());
		} else if (!level.isClientSide()) {
			Optional<BlockPos> moveWithPiston = moveWithPiston(attachPos);
			if (!moveWithPiston.isPresent()) moveWithPiston = moveWithPiston(attachPos.above());
			if (moveWithPiston.isPresent()) {
				this.entityData.set(DATA_ATTACH_POS_ID, moveWithPiston);
			}
		}

		if (attachPos != null) {
			setPosAndOldPos(this, attachPos.getX() + 0.5, attachPos.getY(), attachPos.getZ() + 0.5);
			//if (isAddedToWorld() && level instanceof ServerWorld) {
			//	((ServerWorld)level).updateChunkPos(this); // Forge - Process chunk registration after moving.
			//}
			setBoundingBox(new AABB(
					getX() - 0.5, 
					getY(), 
					getZ() - 0.5, 
					getX() + 0.5, 
					getY() + getBbHeight(), 
					getZ() + 0.5));
		}
	}

	@Nullable
	private Optional<BlockPos> moveWithPiston(BlockPos pistonBlockPos) {
		Level level = level();
		Direction pistonHeadDir = null;
		BlockState blockState = level.getBlockState(pistonBlockPos);
		if (!blockState.isAir() && (blockState.is(Blocks.MOVING_PISTON) || blockState.is(Blocks.PISTON_HEAD))) {
			pistonHeadDir = blockState.getValue(BlockStateProperties.FACING);
		}
		if (pistonHeadDir != null) {
			BlockPos attachPos = getAttachPosition();
			if (attachPos != null) {
				BlockPos newPos = attachPos.relative(pistonHeadDir);
				if (level.isEmptyBlock(newPos) && level.isEmptyBlock(newPos.above())) {
					return Optional.of(newPos);
				}
			}
		}

		return Optional.empty();
	}

	@Override
	public void setPos(double pX, double pY, double pZ) {
		super.setPos(pX, pY, pZ);
		if (this.entityData != null && this.tickCount != 0) {
			Optional<BlockPos> optional = this.entityData.get(DATA_ATTACH_POS_ID);
			//if (this.isAddedToWorld() && this.level instanceof ServerWorld) {
			//	((ServerWorld) level).updateChunkPos(this); // Forge - Process chunk registration after moving.
			//}
			Optional<BlockPos> optional1 = Optional.of(BlockPos.containing(pX, pY, pZ));
			if (!optional1.equals(optional)) {
				this.entityData.set(DATA_ATTACH_POS_ID, optional1);
				this.hasImpulse = true;
			}

		}
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> pKey) {
		if (DATA_ATTACH_POS_ID.equals(pKey)) {
			if (level().isClientSide && !isPassenger()) {
				BlockPos blockpos = getAttachPosition();
				if (blockpos != null) {
					setPosAndOldPos(this, blockpos.getX() + 0.5, blockpos.getY(), blockpos.getZ() + 0.5);
				}
			}
		}
		else if (DAMAGE.equals(pKey)) {
			onDamageApplied();
		}

		super.onSyncedDataUpdated(pKey);
	}

	@Nullable
	public BlockPos getAttachPosition() {
		return this.entityData.get(DATA_ATTACH_POS_ID).orElse(null);
	}

	public void setAttachPosition(@Nullable BlockPos pPos) {
		this.entityData.set(DATA_ATTACH_POS_ID, Optional.ofNullable(pPos));
	}

	public float getCreationAnimProgress(float partialTick) {
		return creationAnimTicks <= 0 ? 1 : (CREATION_ANIM_LEN - creationAnimTicks + partialTick) / CREATION_ANIM_LEN;
	}

	public boolean isFullyFormed() {
		return creationAnimTicks <= 0;
	}


	public BlockState getUpperBlock() {
		return getBlock(blockPosition().above());
	}

	public BlockState getLowerBlock() {
		return getBlock(blockPosition());
	}

	public BlockState getBlock(BlockPos pos) {
		PrevBlockInfo block = angeloRockBlocks.get(pos);
		return block != null ? block.state : Blocks.STONE.defaultBlockState();
	}


	@Override
	public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
		NetworkUtil.writeOptionally(angeloEntity.getEntityLiving(level()), buffer, (buf, entity) -> buf.writeInt(entity.getId()));
		buffer.writeVarInt(creationAnimTicks);
		NetworkUtil.writeCollection(buffer, angeloRockBlocks.values(), PrevBlockInfo.STREAM_CODEC);
		NetworkUtil.writeOptionally(standSkin, buffer, StandSkinPath.STREAM_CODEC);
	}

	@Override
	public void readSpawnData(RegistryFriendlyByteBuf additionalData) {
		Entity angeloEntity = NetworkUtil.readOptional(additionalData, buf -> ClientProxy.getEntityById(buf.readInt())).orElse(null);
		if (angeloEntity instanceof LivingEntity) {
			this.angeloEntity.setEntity(angeloEntity);
		}
		creationAnimTicks = additionalData.readVarInt();
		angeloRockBlocks.clear();
		NetworkUtil.readCollection(additionalData, PrevBlockInfo.STREAM_CODEC).forEach(block -> angeloRockBlocks.put(block.pos, block));
		standSkin = NetworkUtil.readOptional(additionalData, StandSkinPath.STREAM_CODEC).orElse(null);
	}
	
	
	public static void setPosAndOldPos(Entity entity, double x, double y, double z) {
		entity.setPos(x, y, z);
		entity.xo = x;
		entity.yo = y;
		entity.zo = z;
		entity.xOld = x;
		entity.yOld = y;
		entity.zOld = z;
	}


	private static final StandSkinPath defaultSkin = new StandSkinPath(JojoMod.resLoc("crazy_diamond"), Optional.empty());
	protected StandSkinPath standSkin = defaultSkin;
	@Override
	public StandSkinPath getStandSkinId() {
		return standSkin;
	}
	
	@Override
	public void setStandSkinId(StandSkinPath skin) {
		this.standSkin = skin;
	}



	// LootingLevelEvent is kil
	public static int changeLootingViaMixin(Holder<Enchantment> enchantment, LivingEntity entity) {
		if (attackerFortune != null && attackerFortune == entity) {
			Optional<Holder<Enchantment>> fortune = entity.level().registryAccess()
					.lookup(Registries.ENCHANTMENT)
					.flatMap(enchReg -> enchReg.get(Enchantments.FORTUNE));
			if (fortune.isPresent()) {
				return EnchantmentHelper.getEnchantmentLevel(fortune.get(), entity);
			}
		}
		
		return -1;
	}

	
	private static final float ANGELO_ROCK_DMG_MARKER = 0.6359f /*just a random constant number*/;
	@SubscribeEvent
	public static void preventOtherDmgDuringCreation(LivingIncomingDamageEvent event) {
		LivingEntity entity = event.getEntity();
		DamageSource dmgSource = event.getSource();
		boolean isFromAngeloRockCreation = dmgSource.is(DamageTypes.IN_WALL) 
				&& ((DamageSourceModified) dmgSource).jojo_ripples$verticalKnockbackAngleRatio() == ANGELO_ROCK_DMG_MARKER;
		if (!isFromAngeloRockCreation) {
			@Nullable CrazyDAngeloRockPunchEffect angeloRockBeingCreated = UserStandEffects
					.getEffectsTargetedBy(entity, ModStandAbilities.EFFECT_CD_PUNCH_ANGELO_ROCK.get()).findFirst().orElse(null);
			if (angeloRockBeingCreated != null) {
				event.setCanceled(true);
			}
		}
	}
	
	// would be nice to also cancel the death sound
	@SubscribeEvent
	public static void preventDeathDuringCreation(LivingDeathEvent event) {
		LivingEntity entity = event.getEntity();
		@Nullable CrazyDAngeloRockPunchEffect angeloRockBeingCreated = UserStandEffects
				.getEffectsTargetedBy(entity, ModStandAbilities.EFFECT_CD_PUNCH_ANGELO_ROCK.get()).findFirst().orElse(null);
		if (angeloRockBeingCreated != null) {
			CrazyDAngeloRockEntity angeloRock = angeloRockBeingCreated.angeloRockEntity.getEntityCast(entity.level());
			if (angeloRock != null) {
				angeloRock.targetSurvived = false;
			}
			event.setCanceled(true);
			entity.setHealth(0.0001f);
		}
	}

}
