package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.tuple.Pair;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.client.entityanim.LivingAnimState;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.sound.sounds.EntityLingeringSoundInstance;
import com.github.standobyte.jojo.client.sound.sounds.EntityStoppableSoundInstance;
import com.github.standobyte.jojo.entityattachment.ComponentUtil;
import com.github.standobyte.jojo.entityattachment.syncheddata.DataParameter;
import com.github.standobyte.jojo.entityattachment.syncheddata.SyncedDataHolderExtended;
import com.github.standobyte.jojo.init.ModDataAttachmentTypes;
import com.github.standobyte.jojo.init.ModEntityDataSerializers;
import com.github.standobyte.jojo.init.ModParticles;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.mechanics.resolve.ResolveModeEffect;
import com.github.standobyte.jojo.powersystem.Power;
import com.github.standobyte.jojo.powersystem.PowerClass;
import com.github.standobyte.jojo.powersystem.ability.Ability;
import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.AbilityType;
import com.github.standobyte.jojo.powersystem.ability.condition.AvailableAbilities;
import com.github.standobyte.jojo.powersystem.entityaction.ActionPhase;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.entityaction.type.EntityActionType;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntityAbility;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandOffsetFromUser;
import com.github.standobyte.jojo.subsystems.ServerBlockDestroyTracker;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracker;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracking;
import com.github.standobyte.jojo.util.OOPMoment;
import com.github.standobyte.jojo.util.functions.MathUtil;
import com.github.standobyte.jojo.util.functions.XpFormulas;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityBarrageAbility;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityBarrageAbility.BarrageVisuals;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityBarrageAbility.BarrageVisualsAnimTimer;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDAnchorBlockAbility.FoundAnchor;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.BlockBreaking;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.BrokenBlocksChunkData;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.CDBlocksRestoredPacket;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.CDMisplacedBlock;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.EntityMadeFromBlock;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.EntityMadeFromBlock.EntityReference;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.PrevBlockInfo;

import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public class CrazyDRestoreTerrainAbility extends StandEntityAbility {

	public CrazyDRestoreTerrainAbility(AbilityType<?> abilityType, AbilityId abilityId) {
		super(abilityType, abilityId, TerrainRestoration::new);
		setButtonHoldPhase(ActionPhase.PERFORM);
		setDefaultPhaseLength(ActionPhase.RECOVERY, StandEntityBarrageAbility.RECOVERY_LENGTH);
	}
	
	
	@Override
	public Ability replaceWithSubAbility(Power<?> context, AvailableAbilities abilities) {
		FoundAnchor anchor = CrazyDAnchorBlockAbility.getItemToUseAsAnchor(PowerClass.STAND.cast(context));
		if (anchor != null) {
			Ability anchorAbility = abilities.getContextVariation("block_anchor");
			if (anchorAbility != null && anchorAbility.isAbilityAvailable(context)) {
				return anchorAbility;
			}
		}
		
		return super.replaceWithSubAbility(context, abilities);
	}
	
	
	public static class TerrainRestoration extends EntityActionInstance implements SyncedDataHolderExtended {
		public boolean useOtherPlayersInventories = false;
		public CrazyDRestoreTerrainAbility terrainRestoreAbility;
		protected boolean startedFixing;
		protected boolean startedBarraging;
		protected BarrageVisualsAnimTimer clBarrageVisualsTimer = new BarrageVisualsAnimTimer();

		public TerrainRestoration(EntityActionType ability) {
			super(ability);
			this.terrainRestoreAbility = (CrazyDRestoreTerrainAbility) ability;
		}

		@Override
		public void onButtonStopHold() {
			startRecovery();
		}

		// FIXME (1.16.5) try to mitigate the fps drops when lots of blocks are restored simultaneously
		@Override
		public void actionTick() {
			LivingEntity user = getPowerUser();
			Level level = user.level();
			StandEntity stand = performer instanceof StandEntity __ ? __ : null;
			if (!level.isClientSide()) {
				if (phase == ActionPhase.PERFORM) {
					StandPower userPower = StandPower.get(user);
					ServerLevel serverLevel = (ServerLevel) level;
					
					Player playerUser = user instanceof Player ? (Player) user : null;
					boolean creative = playerUser != null ? playerUser.getAbilities().instabuild : false;
					
					Entity cameraEntity = restorationCenterEntity(user, userPower);
					boolean resolveEffect = ResolveModeEffect.getResolveEffectLvl(user) >= 0;
					int manhattanRange = restorationDistManhattan(resolveEffect);
					Vec3 eyePos = cameraEntity.getEyePosition(1.0F);
					Vec3i eyePosI = MathUtil.closestIntVec(eyePos);
					Vec3 lookVec = cameraEntity.getLookAngle();
					
					// TODO terrain restoration stamina cost
					float staminaPerBlock = 0; // getStaminaCostPerBlock(userPower);
					
					double blocksPerTick = blocksPerTick(stand);
					int blocksToRestore;
					if (resolveEffect) blocksToRestore = 64;
					else {
						blocksToRestore = MathUtil.fractionRandomInc(blocksPerTick);
						if (staminaPerBlock > 0) {
							blocksToRestore = Math.min(blocksToRestore, (int) (userPower.getStamina() / staminaPerBlock));
						}
					}
					boolean onlyAimedAt = user.isShiftKeyDown();
					
					Set<BlockPos> originalPosOccupied = new HashSet<>();
					Collection<BlockToFix<?>> blocks = terrainRestoreAbility.getFixableBlocksInRange(serverLevel, 
							eyePosI, manhattanRange, lookVec, eyePos, resolveEffect, onlyAimedAt,
							originalPosOccupied::add);
					
					AABB area = cameraEntity.getBoundingBox().inflate(manhattanRange * 2);
					Vec3 center = area.getCenter();
					List<ItemStack> itemsSource = sourceItemStacks(area, center, user, level, 
							SourceType.MOB_HELD.fromAllNearby(), 
							SourceType.ITEM_ENTITY.fromAllNearby(), 
							playerUser != null ? SourceType.PLAYER_INVENTORY.from(playerUser) : null, 
									useOtherPlayersInventories ? SourceType.PLAYER_INVENTORY.fromAllNearby().sort() : null);
					
					RestoreResult result = restoreBlocks(serverLevel, performer, blocks.stream(), 
							blocksToRestore, eyePosI, 
							creative, resolveEffect && !onlyAimedAt, 
							playerUser, itemsSource);
					result.blocksToForget.addAll(originalPosOccupied);
					
					synchedData.set(IS_RESTORING, result.isRestoring);
					if (result.blockForStaminaCost > 0) {
						userPower.consumeStamina(staminaPerBlock * result.blockForStaminaCost);
						userPower.addExp(result.blockForStaminaCost * 0.04f);
					}
					
					if (startedFixing) {
						startedBarraging |= resolveEffect || blocks.size() >= Math.max((int) (blocksPerTick * 5), 1);
						if (startedBarraging) {
							int count = result.blocksFixParticles.size();
							Optional<Vec3> fixedBlocksAt = result.blocksFixParticles.stream()
									.map(pos -> new Vec3((double) pos.getX() / count, (double) pos.getY() / count, (double) pos.getZ() / count)) // divide each vector early to avoid integer overflow
									.reduce(Vec3::add);
							BARRAGE_VISUALS.set(synchedData, new BarrageVisuals(startedFixing, fixedBlocksAt));
						}
					}
				}
			}
			else {
				BARRAGE_VISUALS.get(synchedData).clientTick(stand, clBarrageVisualsTimer);
			}
		}
		
		@Override
		public void onSetPhase(ActionPhase newPhase) {
			if (newPhase == ActionPhase.RECOVERY) {
				userWalkSpeed = 1;
				if (performer instanceof StandEntity stand) {
					stand.offsetFromUser.resetToIdle();
				}
				synchedData.set(IS_RESTORING, false);
				BARRAGE_VISUALS.set(synchedData, BarrageVisuals.NOT_BARRAGING);
				
				Level level = level();
				if (level.isClientSide() && startedFixing && performer instanceof StandEntity standEntity) {
					ClientsideSoundsHelper.playNonVanillaClassSound(new EntityLingeringSoundInstance(ClientsideSoundsHelper.withStandSkin(
							ModSoundEvents.CRAZY_DIAMOND_FIX_ENDED.get(), standEntity), 
							standEntity.getSoundSource(), 1, 1, standEntity, level));
				}
			}
		}

		protected double blocksPerTick(StandEntity standEntity) {
			return CrazyDHealAbility.crazyDRestorationSpeed(standEntity) * 3;
		}


		public static final EntityDataAccessor<Boolean> IS_RESTORING = SynchedEntityData.defineId(
				TerrainRestoration.class, EntityDataSerializers.BOOLEAN);
		public static final DataParameter<BarrageVisuals> BARRAGE_VISUALS = DataParameter.defineId(
				TerrainRestoration.class, ModEntityDataSerializers.BARRAGE_VISUALS.get(), BarrageVisuals.NOT_BARRAGING);
		@Override
		public void defineSynchedData(Builder builder) {
			builder.define(IS_RESTORING, false);
			BARRAGE_VISUALS.define(builder);
		}

		@Override
		public <T> void onSyncedDataUpdated(T oldValue, T newValue, EntityDataAccessor<T> dataAccessor) {
			if (dataAccessor == IS_RESTORING) {
				Level level = level();
				if (level.isClientSide() && ClientGlobals.canHearStands && (Boolean) newValue && !startedFixing && performer instanceof StandEntity standEntity) {
					ClientsideSoundsHelper.playNonVanillaClassSound(new EntityLingeringSoundInstance(ClientsideSoundsHelper.withStandSkin(
							ModSoundEvents.CRAZY_DIAMOND_FIX_STARTED.get(), standEntity), 
							standEntity.getSoundSource(), 1, 1, standEntity, level));
					
					ClientsideSoundsHelper.playNonVanillaClassSound(new EntityStoppableSoundInstance(ClientsideSoundsHelper.withStandSkin(
							ModSoundEvents.CRAZY_DIAMOND_FIX_LOOP.get(), standEntity), 
							standEntity.getSoundSource(), 1, 1, standEntity, level.random.nextLong(), 
							() -> this.isOver() || this.phase != ActionPhase.PERFORM));
				}
				
				startedFixing = true;
			}
			
			else if (dataAccessor == BARRAGE_VISUALS.param) {
				if (performer instanceof StandEntity stand) {
					BarrageVisuals newVal = (BarrageVisuals) newValue;
					
					if (newVal.isBarraging()) {
						_setStandOffset(stand, new Vec3(0, stand.Y_OFFSET, 1.5), 
								StandOffsetFromUser.Rotations.HEAD_XY, false);
					}
					
					Level level = level();
					if (level.isClientSide()) {
						newVal.onSyncToClient((BarrageVisuals) oldValue, stand, 
								this, clBarrageVisualsTimer, 
								() -> BARRAGE_VISUALS.get(synchedData));
					}
				}
			}
		}
		
		@Override
		public void extractAnim(LivingAnimState animVariables, LivingEntity performer, float partialTick) {
			if (!clBarrageVisualsTimer.extractAnim(animVariables, partialTick, this)) {
				super.extractAnim(animVariables, performer, partialTick);
			}
		}
	}
	
	public static class BlockToFix<B> {
		public B block;
		public BlockPos targetPos;
		public boolean inFixArea;
		
		public BlockToFix(B block, BlockPos targetPos) {
			this.block = block;
			this.targetPos = targetPos;
		}
	}

	/** Includes both fully broken blocks and blocks that have destruction progress from Stand punches */
	protected Collection<BlockToFix<?>> getFixableBlocksInRange(ServerLevel level, 
			Vec3i center, int blockRange, Vec3 lookVec, Vec3 eyePosD, boolean resolve, boolean aimedOnly,
			Consumer<BlockPos> forgetOccupiedBlock) {
		List<PrevBlockInfo> allBlocksInArea = getAllBlocksInArea(level, center, blockRange, resolve);
		
		Collection<BlockToFix<PrevBlockInfo>> blocksDestroyed = getDestroyedBlocksToFix(level, allBlocksInArea, 
				center, blockRange, lookVec, eyePosD, resolve, aimedOnly,
				forgetOccupiedBlock);
		
		Collection<BlockToFix<?>> allFixable = addPartiallyBrokenBlocks(blocksDestroyed, level, 
				center, blockRange, lookVec, eyePosD, resolve, aimedOnly);
		
		return allFixable;
	}
	
	public List<PrevBlockInfo> getAllBlocksInArea(Level level, Vec3i center, int blockRange, boolean randomizedPos) {
		int chunkXMin = center.getX() - blockRange >> 4;
		int chunkXMax = center.getX() + blockRange >> 4;
		int chunkZMin = center.getZ() - blockRange >> 4;
		int chunkZMax = center.getZ() + blockRange >> 4;
		
		List<PrevBlockInfo> allBlocks = new ArrayList<>();
		for (int x = chunkXMin; x <= chunkXMax; x++) {
			for (int z = chunkZMin; z <= chunkZMax; z++) {
				LevelChunk chunk = level.getChunk(x, z);
				if (chunk != null) {
					BrokenBlocksChunkData data = BrokenBlocksChunkData.getExistingData(chunk);
					if (data != null) {
						for (Map.Entry<BlockPos, PrevBlockInfo> blockEntry : data.brokenBlocks.entrySet()) {
							PrevBlockInfo block = blockEntry.getValue();
							if (!(randomizedPos && block.misplaced.isPresent())) {
								allBlocks.add(block);
							}
						}
					}
				}
			}
		}
		
		return allBlocks;
	}
	
	public Collection<BlockToFix<PrevBlockInfo>> getDestroyedBlocksToFix(Level level, List<PrevBlockInfo> allBlocks, 
			Vec3i center, int blockRange, Vec3 lookVec, Vec3 eyePosD, boolean resolve, boolean aimedOnly,
			Consumer<BlockPos> forgetOccupiedBlock) {
		boolean clientSide = level.isClientSide();
		List<BlockToFix<PrevBlockInfo>> blocksToRestore = new ArrayList<>();
		
		for (PrevBlockInfo block : allBlocks) {
			BlockPos targetPos = block.pos;
			BlockToFix<PrevBlockInfo> blockToFix = null;
			
			if (!clientSide) {
				if (!restorationExclude(block, targetPos, level) && blockPosSelectedForRestoration(targetPos,
						lookVec, eyePosD, center, blockRange, resolve, aimedOnly)) {
					if (!canBeADestroyedBlock(level, block.pos)) {
						forgetOccupiedBlock.accept(block.pos);
					}
					else {
						BlockPlaceCheck canPlace = blockCanBePlaced(level, targetPos, block.state);
						if (canPlace.canPlace) {
							blockToFix = new BlockToFix<>(block, targetPos);
						}
					}
				}
			}
			else {
				if (canBeADestroyedBlock(level, block.pos)) {
					BlockPlaceCheck canPlace = blockCanBePlaced(level, targetPos, block.state);
					if (canPlace.canPlace) {
						blockToFix = new BlockToFix<>(block, targetPos);
						blockToFix.inFixArea = blockPosSelectedForRestoration(targetPos,
								lookVec, eyePosD, center, blockRange, resolve, aimedOnly);
					}
				}
			}
			
			if (blockToFix != null) {
				blocksToRestore.add(blockToFix);
			}
		}
		return blocksToRestore;
	}
	
	protected Collection<BlockToFix<?>> addPartiallyBrokenBlocks(Collection<BlockToFix<PrevBlockInfo>> blocks, ServerLevel level, 
			Vec3i center, int blockRange, Vec3 lookVec, Vec3 eyePosD, boolean resolve, boolean aimedOnly) {
		Collection<BlockToFix<?>> list = new ArrayList<>(blocks);
		
		ServerBlockDestroyTracker trackers = ComponentUtil.getExistingDataOrNull(level, ModDataAttachmentTypes.BLOCK_DESTROY);
		if (trackers != null) {
			trackers.blockDestroy.entrySet().stream()
					.filter(entry -> blockPosSelectedForRestoration(entry.getKey(),
							lookVec, eyePosD, center, blockRange, resolve, aimedOnly))
					.map(entry -> new BlockToFix<>(entry.getValue(), entry.getKey()))
					.forEach(list::add);;
		}
		
		// doesn't work anyway
//		for (ServerPlayer player : level.players()) {
//			PlayerBreakingBlock block = BlockBreakingVanilla.getBlockBeingBrokenByPlayer(player);
//			if (block != null && filter.test(block.blockPos)) {
//				list.add(new AbstractMap.SimpleEntry<>(block.blockPos, block));
//			}
//		}
//		
//		AABB lookForZombies = new AABB(
//				center.getX() - blockRange,
//				center.getY() - blockRange,
//				center.getZ() - blockRange,
//				center.getX() + blockRange + 1,
//				center.getY() + blockRange + 1,
//				center.getZ() + blockRange + 1);
//		level.getEntitiesOfClass(Zombie.class, lookForZombies).forEach(zombie -> {
//			ZombieBreakingDoor block = BlockBreakingVanilla.getDoorBeingBrokenByZombie(zombie);
//			if (block != null && filter.test(block.blockPos)) {
//				list.add(new AbstractMap.SimpleEntry<>(block.blockPos, block));
//			}
//		});

		return list;
	}

	// position math

	public static Entity restorationCenterEntity(LivingEntity user, StandPower power) {
		StandEntity standEntity = power.getSummonedStandEntity();
		if (standEntity != null && standEntity.isManuallyControlled()) {
			return standEntity;
		}
		return user;
	}

	public boolean blockPosSelectedForRestoration(BlockPos blockPos, 
			Vec3 entityLookVec, Vec3 entityEyePos, Vec3i restorationCenter, int rangeManhattan, 
			boolean resolve, boolean aimedOnly) {
		if (blockPos.distManhattan(restorationCenter) > rangeManhattan) {
			return false;
		}
		if (aimedOnly) {
			Vec3 pos2 = entityEyePos.add(entityLookVec.scale(rangeManhattan * 2));
			return new AABB(blockPos).clip(entityEyePos, pos2).isPresent();
		}
		else {
			return entityLookVec.dot(Vec3.atCenterOf(blockPos).subtract(entityEyePos).normalize()) >= (resolve ? 0 : 0.7071);
		}
	}

	public static int restorationDistManhattan(boolean resolve) {
		return 12;
	}

	
	public static RestoreResult restoreBlocks(ServerLevel level, Entity trackedEntity, Stream<BlockToFix<?>> blocks, 
			float limit, Vec3i eyePos, 
			boolean isCreative, boolean randomizePos, 
			@Nullable Player playerWithXp, List<ItemStack> itemsSource) {
		RestoreResult result = new RestoreResult();
		if (limit == 0) return result;

		blocks = blocks.sorted(Comparator.comparingInt(
				(BlockToFix<?> blockEntry) -> restorationPriority(blockEntry.block, blockEntry.targetPos, level)).thenComparingInt(
				(BlockToFix<?> blockEntry) -> blockEntry.targetPos.distManhattan(eyePos)));

		blocks.forEach(blockEntry -> {
			BlockPos targetBlockPos = blockEntry.targetPos;
			switch (blockEntry.block) {
				case PrevBlockInfo block -> {
					float blockToRestore = 1;
					if (result.blockForStaminaCost + blockToRestore <= limit) {
						boolean placeBlockNow = true;
						boolean didSmthElse = false;
						if (block.blockShards != null && !block.blockShards.isEmpty()) {
							didSmthElse |= true;
							for (EntityReference shardRef : block.blockShards) {
								EntityMadeFromBlock shard = shardRef.get();
								if (shard != null && shard.isEntityAlive()) {
									placeBlockNow &= shard.crazyDRestore(targetBlockPos);
								}
							}
						}
						
						for (ItemStack item : block.drops) {
							// remote anchor block
							ItemTracker itemTracker = ItemTracking.getItemTracker(item, level);
							if (itemTracker != null) {
								ItemStack actualItem = itemTracker.getItem();
								if (actualItem != null) {
									Entity entity = itemTracker.getAtEntity(level);
									if (entity instanceof ItemFrame itemFrame) {
										ItemStack itemInFrame = itemFrame.getItem();
										itemFrame.setItem(ItemStack.EMPTY);
										itemInFrame = itemInFrame.copy();
										itemFrame.removeFramedMap(itemInFrame);
										itemFrame.playSound(itemFrame.getRemoveItemSound(), 1.0F, 1.0F);
										ItemEntity itemEntity = itemFrame.spawnAtLocation(itemInFrame);
										entity = itemEntity;
									}
									
									if (entity != null && entity.isAlive()) {
										int originalEntityId = entity.getId();
										entity = CrazyDAnchorBlockAbility.entityToMove(entity);
										Vec3 posD = Vec3.atCenterOf(targetBlockPos);
						                boolean isCloseToAnchorPos = CrazyDAnchorBlockAbility.isCloseToAnchorPos(entity, posD);
						                if (!isCloseToAnchorPos) {
						                	CrazyDAnchorBlockAbility.moveWithAnchor(entity, posD);
						                    didSmthElse |= true;
						                }
						                placeBlockNow &= isCloseToAnchorPos;
										itemsSource.add(0, actualItem);
										// TODO if it's a living entity, only add particles to the item itself
										result.entitiesFixParticles.add(originalEntityId);
									}
								}
								
								// XXX take out items from containers
							}
						}
						
						if (placeBlockNow) {
							result.blocksTried.add(targetBlockPos);
							if (tryPlaceBlock(level, targetBlockPos, block.state, isCreative, randomizePos, 
									block, playerWithXp, itemsSource, result)) {
								result.blockForStaminaCost += blockToRestore;
								result.blocksFixParticles.add(targetBlockPos);
								result.isRestoring |= true;
								if (!block.pos.equals(targetBlockPos)) {
									block.misplaced = Optional.of(new CDMisplacedBlock(targetBlockPos, block.state.getBlock()));
									result.blocksToResync.put(block.pos, block);
								}
								else {
									result.blocksToForget.add(block.pos);
								}
							}
						}
						else if (didSmthElse) {
							result.blockForStaminaCost += blockToRestore;
							result.blocksFixParticles.add(targetBlockPos);
							result.isRestoring |= true;
						}
					}
				}
				case BlockBreaking blockBeingBroken -> {
					float curProgress = blockBeingBroken.getProgress();
					float breakProgressToFix = Mth.clamp(limit - result.blockForStaminaCost, 0, curProgress);
					if (breakProgressToFix > 0) {
						blockBeingBroken.setAndSyncProgress(curProgress - breakProgressToFix, targetBlockPos, level);
						result.blockForStaminaCost += breakProgressToFix;
						result.blocksFixParticles.add(targetBlockPos);
						result.isRestoring |= true;
					}
				}
				default -> {}
			}
		});

		if (!result.blocksFixParticles.isEmpty() || !result.entitiesFixParticles.isEmpty()) {
			PacketDistributor.sendToPlayersTrackingEntityAndSelf(trackedEntity, 
					new CDBlocksRestoredPacket(result.blocksFixParticles, result.entitiesFixParticles));
		}
		forgetBrokenBlocks(level, result.blocksToForget);
		
		// for when the broken block data was modified in place, i.e. "misplaced block" data is added
		for (var blockToResync : result.blocksToResync.entrySet()) {
			BlockPos pos = blockToResync.getKey();
			BrokenBlocksChunkData chunkData = __chunkDataCache.computeIfAbsent(
					pos, blockPos -> BrokenBlocksChunkData.getExistingData(level, blockPos));
			if (chunkData != null) {
				chunkData.addBlockToSync(blockToResync.getValue());
			}
		}
		__chunkDataCache.clear();

		return result;
	}

	public static class RestoreResult {
		public boolean isRestoring = false;
		public float blockForStaminaCost = 0;
		public final Set<BlockPos> blocksTried = new HashSet<>();
		public final Set<BlockPos> blocksFixParticles = new HashSet<>();
		public final IntSet entitiesFixParticles = new IntArraySet();
		public final Set<BlockPos> blocksToForget = new HashSet<>();
		public final Map<BlockPos, PrevBlockInfo> blocksToResync = new HashMap<>();
	}
	


	// this whole junk somewhat fixes janky restoration of sand blocks, e.g. an explosion in a desert
	protected static boolean restorationExclude(PrevBlockInfo block, BlockPos targetPos, Level level) {
		if (block.state.getBlock() instanceof FallingBlock) {
			BlockPos blockBelow = targetPos.below();
			if (level.isEmptyBlock(blockBelow)) {
				BrokenBlocksChunkData data = BrokenBlocksChunkData.getExistingData(level, targetPos);
				if (data != null && data.brokenBlocks.containsKey(blockBelow)) {
					return true;
				}
			}
		}

		return !block.state.canSurvive(level, targetPos);
	}

	protected static int restorationPriority(Object blockToFix, BlockPos targetPos, Level level) {
		if (blockToFix instanceof PrevBlockInfo block) {
			if (block.state.getBlock() instanceof FallingBlock && !level.isEmptyBlock(targetPos)) {
				return 0;
			}
		}
		return 1;
	}


	public static boolean tryPlaceBlock(Level level, BlockPos blockPos, BlockState blockState, boolean isCreative, boolean randomizePos, 
			PrevBlockInfo prevBlockInfo, @Nullable Player consumeXpFrom, List<ItemStack> itemsSource, RestoreResult result) {
		List<ItemStack> restorationCost = prevBlockInfo.drops;
		int xpCost = prevBlockInfo.xp;
		
		if (!isCreative && xpCost > 0 && (consumeXpFrom == null || XpFormulas.getTotalExperience(consumeXpFrom) < xpCost)) {
			return false;
		}

		CDMisplacedBlock misplaced = prevBlockInfo.misplaced.orElse(null);
		if (misplaced != null) {
			BlockState misplacedBlock = level.getBlockState(misplaced.misplacedPos());
			
			if (!CDMisplacedBlock.isBasicallySameBlock(misplacedBlock.getBlock(), misplaced.block())) {
				return false;
			}
		}
		
		if (randomizePos) {
			RandomSource RANDOM = OOPMoment.RANDOM;
			BlockPos randomPos = blockPos = blockPos.offset(
					RANDOM.nextBoolean() ? RANDOM.nextInt(3) - 1 : 0, 
					RANDOM.nextInt(2) + 1,
					RANDOM.nextBoolean() ? RANDOM.nextInt(3) - 1 : 0);
			if (blockCanBePlaced(level, blockPos, blockState).canPlace) {
				boolean differentBlockAtRandomPos = false;
				BrokenBlocksChunkData data = BrokenBlocksChunkData.getChunkData(level, randomPos);
				if (data != null && data.wasBlockBroken(randomPos)) {
					differentBlockAtRandomPos = true;
				}
				if (!differentBlockAtRandomPos) {
					blockPos = randomPos;
				}
			}
		}
		
		if (blockCanBePlaced(level, blockPos, blockState).canPlace
				&& (consumeNeededItems(restorationCost, itemsSource, null) || isCreative)) {
			prevBlockInfo.drops.clear();
			
			if (!isCreative && consumeXpFrom != null && xpCost > 0) {
				consumeXpFrom.giveExperiencePoints(-xpCost);
				prevBlockInfo.xp = 0;
			}
			
			if (misplaced != null) {
				BlockPos misplacedPos = misplaced.misplacedPos();
				if (result != null) {
					result.blocksFixParticles.add(misplacedPos);
				}
				level.setBlock(misplacedPos, Blocks.AIR.defaultBlockState(), 3);
				prevBlockInfo.misplaced = Optional.empty();
			}
			
			blockState = Block.updateFromNeighbourShapes(blockState, level, blockPos);
			level.setBlockAndUpdate(blockPos, blockState);
			return true;
		}
		else {
			return false;
		}
	}

	public static BlockPlaceCheck blockCanBePlaced(Level level, BlockPos targetPos, BlockState placedBlockState) {
		if (!isBlockFree(level, targetPos)) {
			return BlockPlaceCheck.OCCUPIED;
		}
		if (!placedBlockState.canSurvive(level, targetPos)) {
			return BlockPlaceCheck.CANT_SURVIVE;
		}
		return BlockPlaceCheck.FREE;
	}
	
	public static boolean isBlockFree(Level level, BlockPos blockPos) {
		return FallingBlock.isFree(level.getBlockState(blockPos));
	}
	
	public enum BlockPlaceCheck {
		FREE(true),
		OCCUPIED(false),
		CANT_SURVIVE(false);
		
		public final boolean canPlace;

		private BlockPlaceCheck(boolean canPlace) {
			this.canPlace = canPlace;
		}
	}
	
	public static boolean canBeADestroyedBlock(Level level, BlockPos pos) {
		BlockState curBlockState = level.getBlockState(pos);
		return curBlockState.isAir() || curBlockState.is(BlockTags.FIRE) || curBlockState.liquid();
	}

	// methods to be called from outside

	@Nullable
	public static PrevBlockInfo rememberBrokenBlock(Level level, BlockPos pos, BlockState state, 
			Optional<BlockEntity> tileEntity, List<ItemStack> drops) {
		Block block = state.getBlock();
		if (block instanceof FireBlock) return null;

		BrokenBlocksChunkData data = BrokenBlocksChunkData.getChunkData(level, pos);
		if (data != null) {
			return data.saveBrokenBlock(pos, state, tileEntity, drops);
		}
		return null;
	}

	static HashMap<BlockPos, BrokenBlocksChunkData> __chunkDataCache = new HashMap<>();
	public static void forgetBrokenBlocks(Level level, Collection<BlockPos> posCollection) {
		for (BlockPos pos : posCollection) {
			BrokenBlocksChunkData chunkData = __chunkDataCache.computeIfAbsent(
					pos, blockPos -> BrokenBlocksChunkData.getExistingData(level, blockPos));
			if (chunkData != null) {
				chunkData.removeBrokenBlock(pos);
			}
		}
		__chunkDataCache.clear();
	}

	// item cost stuff
	
	public static enum SourceType {
		MOB_HELD {
			@Override
			protected void addItems(List<ItemStack> items, Stream<Entity> entities) {
				entities.map(entity -> ((LivingEntity) entity)).forEach(mob -> {
					for (InteractionHand hand : InteractionHand.values()) {
						ItemStack item = mob.getItemInHand(hand);
						if (!item.isEmpty()) {
							items.add(item);
						}
					}
				});
			}
		},
		ITEM_ENTITY {
			@Override
			protected void addItems(List<ItemStack> items, Stream<Entity> entities) {
				entities.map(entity -> ((ItemEntity) entity).getItem())
				.filter(item -> !item.isEmpty())
				.forEach(items::add);
			}
		},
		PLAYER_INVENTORY {
			@Override
			protected void addItems(List<ItemStack> items, Stream<Entity> entities) {
				entities.map(entity -> ((Player) entity).getInventory())
				.forEach(inventory -> {
					int size = inventory.getContainerSize();
					for (int i = 0; i < size; i++) {
						ItemStack inventoryItem = inventory.getItem(i);
						if (inventoryItem != null && !inventoryItem.isEmpty()) {
							items.add(inventoryItem);
						}
					}
				});
			}
		},
		OTHER {
			@Override
			protected void addItems(List<ItemStack> items, Stream<Entity> entities) {}
		};

		public ItemsSource fromAllNearby() {
			return new ItemsSource(this, (Entity[]) null);
		}

		public ItemsSource from(Entity... entity) {
			return new ItemsSource(this, entity);
		}

		protected abstract void addItems(List<ItemStack> items, Stream<Entity> from);
	}

	public static class ItemsSource {
		protected final SourceType type;
		protected boolean sort = false;
		@Nullable protected final Stream<Entity> entity;

		protected ItemsSource(SourceType type, Entity... entities) {
			this.type = type;
			this.entity = entities != null ? Stream.of(entities) : null;
		}

		public ItemsSource sort() {
			this.sort = true;
			return this;
		}
	}

	public static List<ItemStack> sourceItemStacks(AABB entitiesArea, Vec3 center, LivingEntity user, Level level, 
			ItemsSource... order) {
		Map<SourceType, List<Entity>> entitiesAround = level.getEntities(user, entitiesArea,
				EntitySelector.NO_SPECTATORS.and(e -> !e.isRemoved()))
				.stream().collect(Collectors.groupingBy(e -> {
					if (e instanceof ItemEntity) {
						return SourceType.ITEM_ENTITY;
					}
					if (e instanceof LivingEntity) {
						if (e instanceof Player) {
							return SourceType.PLAYER_INVENTORY;
						}
						if (e instanceof Mob) {
							return SourceType.MOB_HELD;
						}
					}
					return SourceType.OTHER;
				}));
		List<ItemStack> itemsSource = new ArrayList<>();

		for (ItemsSource itemsHandler : order) {
			if (itemsHandler == null) continue;

			Stream<Entity> entities = itemsHandler.entity;
			if (entities == null && entitiesAround.containsKey(itemsHandler.type)) {
				entities = entitiesAround.get(itemsHandler.type).stream();
			}
			if (entities == null) continue;

			entities = entities.filter(Objects::nonNull);
			if (itemsHandler.sort) {
				entities = entities.sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(center)));
			}
			itemsHandler.type.addItems(itemsSource, entities);
		}

		return itemsSource;
	}

	public static boolean consumeNeededItems(List<ItemStack> restorationCost, List<ItemStack> itemsSource, 
			@Nullable List<ItemStack> collectConsumedItems) {
		if (restorationCost.isEmpty()) {
			return true;
		}
		if (restorationCost.size() == 1 && restorationCost.get(0).getCount() == 1) {
			return consumeSingleItem(restorationCost.get(0), itemsSource, collectConsumedItems);
		}

		List<ItemStack> costCopied = restorationCost.stream().map(ItemStack::copy).collect(Collectors.toList());
		Map<ItemStack, Pair<List<ItemStack>, MutableInt>> itemsFound = Util.make(new HashMap<>(), map -> {
			costCopied.forEach(item -> map.put(item, Pair.of(new ArrayList<>(), new MutableInt())));
		});

		for (ItemStack item : itemsSource) {
			sortItem(itemsFound, costCopied, item);
		}


		if (itemsFound.entrySet().stream().allMatch(entry -> {
			ItemStack neededItem = entry.getKey();
			Pair<List<ItemStack>, MutableInt> existingItems = entry.getValue();
			return existingItems.getRight().getValue() >= neededItem.getCount();
		})) {
			itemsFound.entrySet().stream().forEach(entry -> {
				ItemStack neededItem = entry.getKey();
				Pair<List<ItemStack>, MutableInt> existingItems = entry.getValue();
				existingItems.getLeft().stream().anyMatch(consumedItem -> {
					int count = Math.min(neededItem.getCount(), consumedItem.getCount());
					if (collectConsumedItems != null) {
						ItemStack remembered = consumedItem.copy();
						remembered.setCount(count);
					}
					consumedItem.shrink(count);
					neededItem.shrink(count);
					return neededItem.isEmpty();
				});
			});
			return true;
		}
		return false;
	}

	protected static boolean consumeSingleItem(ItemStack neededSingleItem, List<ItemStack> itemsSource, 
			@Nullable List<ItemStack> collectConsumedItems) {
		for (ItemStack item : itemsSource) {
			if (stacksMatch(neededSingleItem, item)) {
				if (collectConsumedItems != null) {
					ItemStack remember = item.copy();
					remember.setCount(1);
					collectConsumedItems.add(remember);
				}
				item.shrink(1);
				return true;
			}
		}

		return false;
	}

	protected static void sortItem(Map<ItemStack, Pair<List<ItemStack>, MutableInt>> sortMap, List<ItemStack> cost, ItemStack existingItem) {
		cost.stream().filter(costItem -> stacksMatch(costItem, existingItem)).findFirst().ifPresent(neededItem -> {
			if (!sortMap.containsKey(neededItem)) {
				// i made sure to fill the map, so it should instead fail-fast if this actually happens somehow
				return;
			}
			Pair<List<ItemStack>, MutableInt> entry = sortMap.get(neededItem);
			entry.getLeft().add(existingItem);
			entry.getRight().add(existingItem.getCount());
		});
	}

	public static boolean stacksMatch(ItemStack neededItem, ItemStack itemInQuestion) {
		return (!itemInQuestion.isEmpty() && itemInQuestion.getItem() == neededItem.getItem()
				&& ItemStack.isSameItemSameComponents(itemInQuestion, neededItem));
	}


//	@Override
//	public void phaseTransition(Level level, StandEntity standEntity, StandPower standPower, 
//			@Nullable ActionPhase from, @Nullable ActionPhase to, StandEntityTask task, int nextPhaseTicks) {
//		if (level.isClientSide()) {
//			if (to == ActionPhase.PERFORM) {
//				ClientTickingSoundsHelper.playStandEntityCancelableActionSound(standEntity, 
//						ModSounds.CRAZY_DIAMOND_FIX_LOOP.get(), this, ActionPhase.PERFORM, 1.0F, 1.0F, true);
//			}
//			else if (from == ActionPhase.PERFORM) {
//				standEntity.playSound(ModSounds.CRAZY_DIAMOND_FIX_ENDED.get(), 1.0F, 1.0F, ClientUtil.getClientPlayer());
//			}
//		}
//	}
//
//	@Override
//	public float getStaminaCostTicking(StandPower power) {
//		return 0;
//	}
//
//	public float getStaminaCostPerBlock(StandPower power) {
//		return super.getStaminaCostTicking(power);
//	}


	public static void addParticlesAroundBlock(Level level, BlockPos blockPos, RandomSource random) {
		if (level.isClientSide() && ClientGlobals.canSeeStands) {
			Vec3 posLLCorner = Vec3.atLowerCornerOf(blockPos).subtract(0.25, 0.25, 0.25);
			for (int i = 0; i < 12; i++) {
				level.addParticle(ModParticles.CD_RESTORATION.get(), 
						posLLCorner.x + random.nextDouble() * 1.5, 
						posLLCorner.y + random.nextDouble() * 1.5, 
						posLLCorner.z + random.nextDouble() * 1.5, 
						0, 0, 0);
			}
		}
	}
	

	protected String resolveSpriteName;
	
	@Override
	protected void initVariationAssets() {
		this.resolveSpriteName = this.spriteName + "_improper";
	}
	
	@Override
	public String getSpriteName(Power<?> context) {
		if (context != null) {
			LivingEntity user = context.getUser();
			if (user != null && ResolveModeEffect.getResolveEffectLvl(user) >= 0) {
				return resolveSpriteName;
			}
		}

		return super.getSpriteName(context);
	}

}
