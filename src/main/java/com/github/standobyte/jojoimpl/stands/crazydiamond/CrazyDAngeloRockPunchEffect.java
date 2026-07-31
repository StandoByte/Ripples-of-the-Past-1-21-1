package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.github.standobyte.jojo.client.ClientGlobals;
import com.github.standobyte.jojo.customobjects.DamageSourceModified;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.mechanics.KnockbackCollisionImpact;
import com.github.standobyte.jojo.powersystem.ability.condition.ConditionCheck;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.effect.StandEffectInstance;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.util.functions.JojoModUtil;
import com.github.standobyte.jojo.util.functions.NBTUtil;
import com.github.standobyte.jojo.util.objects_java.TickDeltaCounter;
import com.github.standobyte.jojo.util.objects_mc.EntityResolver;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDRestoreTerrainAbility.RestoreResult;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDRestoreTerrainAbility.SourceType;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.BrokenBlocksChunkData;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.CDBlocksRestoredPacket;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.PrevBlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public class CrazyDAngeloRockPunchEffect extends StandEffectInstance {
	public boolean keepMobsInside = true;
	public boolean useOtherPlayersInventories = false;
	
	private boolean triedSummonRockEntity = false;
	public EntityResolver.Generic<CrazyDAngeloRockEntity> angeloRockEntity = new EntityResolver.Generic<>(CrazyDAngeloRockEntity.class);

	private Map<BlockPos, PrevBlockInfo> brokenBlocks;
	private Set<BlockPos> failedToRestore = new HashSet<>();
	private boolean restoreAllBlocksFailed;
	@Nullable private BlockPos lastTargetPos;

	public CrazyDAngeloRockPunchEffect(EntityCustomEffectType<?> effectType) {
		super(effectType);
		isFromStandAction = true;
	}

	@Override
	protected void start() {
	}
	
	@Override
	public boolean punchTargetPre(EntityActionInstance action, ActionTarget target, DamageSource damageSource) {
		((DamageSourceModified) damageSource).jojo_ripples$setNonLethal();
		return false;
	}

	@Override
	public void punchTargetPost(EntityActionInstance action, ActionTarget target, boolean success, float damageDealt) {
		if (success && target.getEntity() instanceof LivingEntity targetLiving) {
			setTargetEntity(targetLiving);
		}
		else {
			remove();
		}
	}

	@Override
	protected void tick() {
		if (!level.isClientSide()) {
			LivingEntity target = getTargetLiving();
			
			if (standAction == null || standAction.isOver() && target == null) {
				remove();
				return;
			}
			
			if (target != null && !triedSummonRockEntity) {
				KnockbackCollisionImpact kbCollision = KnockbackCollisionImpact.getHandler(target);
				if (kbCollision == null) {
					remove();
					return;
				}
				boolean isYetToBreakStone = kbCollision.isActive();
				if (!isYetToBreakStone) {
					ConditionCheck tryStartAngeloRock = tryStartAngeloRock(target, kbCollision);
					if (!tryStartAngeloRock.positive()) {
						JojoModUtil.sendOverlayMsg(getStandUser(), tryStartAngeloRock.warning());
					}
					triedSummonRockEntity = true;
				}
			}
			
			boolean hasBlocksToRestore = brokenBlocks != null && !brokenBlocks.isEmpty();
			if (hasBlocksToRestore) {
				Entity entity = angeloRockEntity.getEntity(level);
				BlockPos centerPos;
				if (entity == null) {
					entity = target;
				}
				
				if (entity != null) {
					centerPos = entity.blockPosition();
				}
				else {
					centerPos = lastTargetPos;
				}
				
				if (centerPos == null)  {
					entity = getStandUser();
					if (entity != null) {
						centerPos = entity.blockPosition();
					}
				}
				
				if (centerPos != null) {
					restoreBrokenBlocks(centerPos, (ServerLevel) level);
				}
			}
			else {
				if (triedSummonRockEntity) {
					CrazyDAngeloRockEntity angeloRock = angeloRockEntity.getEntityCast(level);
					if (angeloRock == null || !angeloRock.isAlive() || angeloRock.isFullyFormed()) {
						remove();
						return;
					}
				}
			}
		}
	}

	@Override
	protected void stop() {
		CrazyDAngeloRockEntity angeloRock = angeloRockEntity.getEntityCast(level);
		if (angeloRock != null && !angeloRock.isFullyFormed()) {
			angeloRock.breakRock();
		}
	}

	@Override
	public void setTargetEntity(@Nullable Entity target) {
		Entity curTarget = getTarget();
		if (target == null && curTarget != null && !curTarget.isAlive()) {
			lastTargetPos = curTarget.blockPosition();
		}
		super.setTargetEntity(target);
	}

	@Override
	protected void writeAdditionalSaveData(CompoundTag nbt, HolderLookup.Provider registries) {
		nbt.putBoolean("TriedSummonRock", triedSummonRockEntity);
		nbt.putBoolean("SaveMob", keepMobsInside);
		angeloRockEntity.saveNbt(nbt, "Entity");

		if (brokenBlocks != null && !brokenBlocks.isEmpty()) {
			ListTag blocksBrokenNbt = new ListTag();
			for (PrevBlockInfo block : brokenBlocks.values()) {
				blocksBrokenNbt.add(block.toNBT(registries, true));
			}
			nbt.put("FixBlocks", blocksBrokenNbt);
		}

		NBTUtil.put(nbt, "LastTargetPos", lastTargetPos, BlockPos.CODEC);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag nbt, HolderLookup.Provider registries) {
		triedSummonRockEntity = nbt.getBoolean("TriedSummonRock");
		keepMobsInside = nbt.getBoolean("SaveMob");
		angeloRockEntity.loadNbt(nbt, "Entity");

		brokenBlocks = null;
		ListTag blocksBrokenNbt = nbt.getList("FixBlocks", Tag.TAG_COMPOUND);
		if (!blocksBrokenNbt.isEmpty()) {
			brokenBlocks = new HashMap<>();
			blocksBrokenNbt.forEach(blockNBT -> {
				PrevBlockInfo block = PrevBlockInfo.fromNBT((CompoundTag) blockNBT, registries, true);
				if (block != null) {
					brokenBlocks.put(block.pos, block);
				}
			});
		}

		lastTargetPos = NBTUtil.getOptional(nbt, "LastTargetPos", BlockPos.CODEC).orElse(null);
	}

//	public boolean preventTargetDeath() {
//		if (!triedSummonRockEntity) {
//			return true;
//		}
//		Entity angeloRock = angeloRockEntity.getEntity(level);
//		return angeloRock != null && angeloRock.isAlive();
//	}


	private static boolean canUseBlock(BlockState blockState) {
		return true;//blockState.getMaterial() == Material.STONE;
	}

	private ConditionCheck tryStartAngeloRock(LivingEntity target, KnockbackCollisionImpact kbCollision) {
		List<BlockPos> brokenBlocksPos = kbCollision.blocksDestroyedByLastExplosion;
		if (brokenBlocksPos == null || brokenBlocksPos.isEmpty()) {
			return ConditionCheck.createNegative("angelo_no_block_broken");
		}

		LivingEntity user = getStandUser();
		Level level = target.level();
		Map<ChunkPos, Optional<BrokenBlocksChunkData>> chunkCache = new HashMap<>();
		brokenBlocks = brokenBlocksPos.stream()
				.map(blockPos -> {
					ChunkPos chunkPos = new ChunkPos(blockPos);
					Optional<BrokenBlocksChunkData> chunkData = chunkCache.computeIfAbsent(chunkPos, pos -> {
						LevelChunk chunk = level.getChunk(pos.x, pos.z);
						return Optional.ofNullable(chunk).map(BrokenBlocksChunkData::getExistingData);
					});
					PrevBlockInfo prevBlock = chunkData.map(chunk -> chunk.getBrokenBlockAt(blockPos)).orElse(null);
					return prevBlock;
				})
				.filter(Objects::nonNull)
				.collect(Collectors.toMap(block -> block.pos, Function.identity()));

//		float hpLimit = Math.max(10, target.getHealth() * 0.05f);
//		if (target.getHealth() > hpLimit) {
//			return ConditionCheck.createNegative("target_too_many_health");
//		}

		Map<BlockPos, BlockWithDist> brokenStoneBlocks = brokenBlocks.entrySet().stream()
				.filter(entry -> canUseBlock(entry.getValue().state))
				.collect(Collectors.toMap(Map.Entry::getKey, entry -> new BlockWithDist(entry.getValue())));
		if (brokenStoneBlocks.size() < 2) {
			return ConditionCheck.createNegative("angelo_no_stone_broken");
		}

		Vec3 targetPos = target.position();
		Optional<FindBlockEntry> closestAngeloRockBlocks = brokenStoneBlocks.values().stream()
				.map(entry -> {
					PrevBlockInfo block = entry.block;

					BlockPos posAbove = block.pos.above();
					BlockPos posBelow = block.pos.below();

					BlockWithDist brokenBlockAbove = brokenStoneBlocks.get(posAbove);
					if (brokenBlockAbove != null && entry.getDistLower(targetPos) <= 3) {
						return new FindBlockEntry(entry, brokenBlockAbove, 1);
					}
					BlockWithDist brokenBlockBelow = brokenStoneBlocks.get(posBelow);
					if (brokenBlockBelow != null && brokenBlockBelow.getDistLower(targetPos) <= 3) {
						return new FindBlockEntry(brokenBlockBelow, entry, 1);
					}

					if (!brokenBlocks.containsKey(posAbove)) {
						BlockState curBlockAbove = level.getBlockState(posAbove);
						if (curBlockAbove.isAir()) {
							return new FindBlockEntry(entry, null, 2);
						}
						else if (canUseBlock(curBlockAbove)) {
							return new FindBlockEntry(entry, null, 2).breakUpperBlock(posAbove);
						}
					}
					if (!brokenBlocks.containsKey(posBelow)) {
						BlockState curBlockBelow = level.getBlockState(posBelow);
						if (curBlockBelow.isAir()) {
							return new FindBlockEntry(null, entry, 2);
						}
						else if (canUseBlock(curBlockBelow)) {
							return new FindBlockEntry(null, entry, 2).breakLowerBlock(posBelow);
						}
					}

					return null;
				})
				.filter(Objects::nonNull)
				.sorted(Comparator.comparingInt((FindBlockEntry entry) -> entry.priority).thenComparing(
						Comparator.comparingDouble((FindBlockEntry entry) -> entry.getDist(targetPos))))
				.findAny();
		if (!closestAngeloRockBlocks.isPresent()) {
			return ConditionCheck.createNegative("angelo_no_stone_broken");
		}

		FindBlockEntry angeloRockBlocks = closestAngeloRockBlocks.get();
		BrokenBlocksChunkData blocksData = chunkCache.get(angeloRockBlocks.getChunkPos()).orElse(null);
		angeloRockBlocks.resolveAngeloBlocks(level, brokenStoneBlocks, blocksData, targetPos, JojoModUtil.dropBrokenBlock(user));

		if (angeloRockBlocks.lower == null || angeloRockBlocks.lower.block == null || angeloRockBlocks.upper == null || angeloRockBlocks.upper.block == null) {
			return ConditionCheck.createNegative("angelo_no_stone_broken");
		}
		@Nonnull PrevBlockInfo blockLower = angeloRockBlocks.lower.block;
		@Nonnull PrevBlockInfo blockUpper = angeloRockBlocks.upper.block;
		if (blocksData != null) {
			blocksData.removeBrokenBlock(blockLower.pos);
			blocksData.removeBrokenBlock(blockUpper.pos);
		}
		brokenBlocks.remove(blockLower.pos);
		brokenBlocks.remove(blockUpper.pos);

		if (!blockUpper.pos.equals(blockLower.pos.above())) {
			boolean keep = blockUpper.alwaysKeepNBT;
			blockUpper = new PrevBlockInfo(blockLower.pos.above(), blockUpper.state, blockUpper.drops);
			blockUpper.alwaysKeepNBT = keep;
		}
		if (!blockLower.pos.equals(blockUpper.pos.below())) {
			boolean keep = blockLower.alwaysKeepNBT;
			blockLower = new PrevBlockInfo(blockUpper.pos.below(), blockLower.state, blockLower.drops);
			blockLower.alwaysKeepNBT = keep;
		}

		// FIXME test if the block drops match
		//JojoModUtil.sayVoiceLine(user, ModSoundEvents.JOSUKE_PRAY_FOR_ETERNITY.get(), null, 1, 1, 0, false);
		Direction angeloRockFace = Direction.fromYRot(target.getYRot());
		CrazyDAngeloRockEntity angeloRock = CrazyDAngeloRockEntity.turnIntoRock(level, target, 
				Vec3.atBottomCenterOf(blockLower.pos), angeloRockFace.toYRot(), StandPower.get(user), 
				blockLower, blockUpper);
		angeloRock.keepMobInside = keepMobsInside;
		this.angeloRockEntity.setEntity(angeloRock);

		List<ItemStack> itemsSource = itemsSource(angeloRock.blockPosition());
		List<ItemStack> blockDrops = new ArrayList<>();
		CrazyDRestoreTerrainAbility.consumeNeededItems(blockUpper.drops, itemsSource, blockDrops);
		CrazyDRestoreTerrainAbility.consumeNeededItems(blockLower.drops, itemsSource, blockDrops);
		angeloRock.setBlockDrops(blockDrops);

		return ConditionCheck.POSITIVE;
	}

	private static class BlockWithDist {
		public final PrevBlockInfo block;
		private double distLower = -1;
		private double distUpper = -1;

		private BlockWithDist(PrevBlockInfo block) {
			this.block = block;
		}

		public double getDistLower(Vec3 targetPos) {
			if (distLower == -1) {
				distLower = targetPos.distanceToSqr(block.pos.getX() + 0.5, block.pos.getY(), block.pos.getZ() + 0.5);
			}
			return distLower;
		}

		public double getDistUpper(Vec3 targetPos) {
			if (distUpper == -1) {
				distUpper = targetPos.distanceToSqr(block.pos.getX() + 0.5, block.pos.getY() + 1, block.pos.getZ() + 0.5);
			}
			return distUpper;
		}
	}

	private static class FindBlockEntry {
		public BlockWithDist lower;
		public BlockWithDist upper;
		public BlockPos breakLowerStone;
		public BlockPos breakUpperStone;
		public final int priority;

		private FindBlockEntry(BlockWithDist lower, BlockWithDist upper, int priority) {
			this.lower = lower;
			this.upper = upper;
			this.priority = priority;
		}

		public FindBlockEntry breakLowerBlock(BlockPos blockPos) {
			breakLowerStone = blockPos;
			return this;
		}

		public FindBlockEntry breakUpperBlock(BlockPos blockPos) {
			breakUpperStone = blockPos;
			return this;
		}

		public double getDist(Vec3 targetPos) {
			if (lower != null) {
				return lower.getDistLower(targetPos);
			}
			else if (upper != null) {
				return upper.getDistUpper(targetPos);
			}
			throw new IllegalStateException();
		}

		public ChunkPos getChunkPos() {
			if (lower != null) {
				return new ChunkPos(lower.block.pos);
			}
			else if (upper != null) {
				return new ChunkPos(upper.block.pos);
			}
			throw new IllegalStateException();
		}

		public void resolveAngeloBlocks(Level level, Map<BlockPos, BlockWithDist> brokenStoneBlocks, 
				BrokenBlocksChunkData blocksData, Vec3 targetPos, boolean dropBlock) {
			if (lower == null && upper == null) {
				throw new IllegalStateException();
			}
			if (lower == null) {
				if (breakLowerStone != null) {
					JojoModUtil.destroyBlock(level, breakLowerStone, dropBlock, null);
					lower = new BlockWithDist(blocksData.getBrokenBlockAt(breakLowerStone));
				}
				else {
					brokenStoneBlocks.remove(upper.block.pos);
					lower = brokenStoneBlocks.values().stream().min(Comparator.comparingDouble(entry -> entry.getDistLower(targetPos))).get();
				}
			}
			else if (upper == null) {
				if (breakUpperStone != null) {
					JojoModUtil.destroyBlock(level, breakUpperStone, dropBlock, null);
					upper = new BlockWithDist(blocksData.getBrokenBlockAt(breakUpperStone));
				}
				else {
					brokenStoneBlocks.remove(lower.block.pos);
					upper = brokenStoneBlocks.values().stream().min(Comparator.comparingDouble(entry -> entry.getDistUpper(targetPos))).get();
				}
			}
		}
	}


	protected void restoreBrokenBlocks(BlockPos center, ServerLevel level) {
		LivingEntity user = getStandUser();
		int limit = 2;
		
		Stream<PrevBlockInfo> blocks = brokenBlocks.values().stream().filter(block -> !failedToRestore.contains(block.pos));
		
		RestoreResult result = CrazyDRestoreTerrainAbility.restoreBlocks(level, user, 
				blocks.map(block -> new CrazyDRestoreTerrainAbility.BlockToFix<>(block, block.pos)), 
				limit, center, 
				!JojoModUtil.dropBrokenBlock(user), false, 
				null, itemsSource(center));

		boolean restoredThisTick = !result.blocksToForget.isEmpty();
		if (restoredThisTick && !result.blocksTried.isEmpty()) {
			result.blocksToForget.forEach(brokenBlocks::remove);
			restoreAllBlocksFailed = false;
		}
		else {
			restoreAllBlocksFailed |= failedToRestore.isEmpty();
			failedToRestore.addAll(result.blocksTried);
			if (result.blocksTried.isEmpty() || failedToRestore.size() >= brokenBlocks.size()) {
				if (restoreAllBlocksFailed) {
					// one of the 2 conditions to remove the effect
					brokenBlocks.clear();
				}
				else {
					failedToRestore.clear();
				}
			}
		}

		if (!result.blocksFixParticles.isEmpty() || !result.entitiesFixParticles.isEmpty()) {
			PacketDistributor.sendToPlayersTrackingEntityAndSelf(user, 
					new CDBlocksRestoredPacket(result.blocksFixParticles, result.entitiesFixParticles));
		}
	}

	protected List<ItemStack> itemsSource(BlockPos center) {
		LivingEntity user = getStandUser();
		AABB area = new AABB(
                center.getX(), center.getY(), center.getZ(),
                center.getX(), center.getY(), center.getZ()).inflate(8);
		Entity target = getTarget();
		List<ItemStack> itemsSource = CrazyDRestoreTerrainAbility.sourceItemStacks(area, Vec3.atBottomCenterOf(center), user, level, 
				target instanceof Player ? SourceType.PLAYER_INVENTORY.from(target) : null, 
						SourceType.MOB_HELD.fromAllNearby(), 
						SourceType.ITEM_ENTITY.fromAllNearby(), 
						user instanceof Player ? SourceType.PLAYER_INVENTORY.from(user) : null, 
						useOtherPlayersInventories ? SourceType.PLAYER_INVENTORY.fromAllNearby().sort() : null);
		return itemsSource;
	}


	protected TickDeltaCounter clientParticlesArm = new TickDeltaCounter();
	@Override
	public void onFrame(float tickDelta) {
		if (ClientGlobals.canSeeStands && CrazyDMishealingPunchEffect.isDoingPunchWithEffect(this)) {
			CrazyDMishealingPunchEffect.addParticlesOnFist(this, tickDelta, clientParticlesArm, HumanoidArm.LEFT);
		}
	}

}
