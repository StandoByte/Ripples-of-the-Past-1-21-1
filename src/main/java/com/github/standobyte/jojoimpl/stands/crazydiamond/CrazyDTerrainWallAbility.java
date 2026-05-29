package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.AbilityType;
import com.github.standobyte.jojo.util.functions.MathUtil;
import com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks.PrevBlockInfo;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CrazyDTerrainWallAbility extends CrazyDRestoreTerrainAbility {

	public CrazyDTerrainWallAbility(AbilityType<?> abilityType, AbilityId abilityId) {
		super(abilityType, abilityId);
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	protected Collection<BlockToFix<?>> getFixableBlocksInRange(ServerLevel level, 
			Vec3i center, int blockRange, Vec3 lookVec, Vec3 eyePosD, boolean resolve, boolean aimedOnly,
			Consumer<BlockPos> forgetOccupiedBlock) {
		List<PrevBlockInfo> allBlocksInArea = getAllBlocksInArea(level, center, blockRange, resolve);
		
		Collection<BlockToFix<PrevBlockInfo>> blocksDestroyed = getDestroyedBlocksToFix(level, allBlocksInArea, 
				center, blockRange, lookVec, eyePosD, resolve, aimedOnly,
				forgetOccupiedBlock);
		
		/* other kinds of fixable blocks are not included
		 *   blocks with cracks from Stand punches
		 *   walls brought back to original places
		 */
		
		return (Collection<BlockToFix<?>>) (Collection) blocksDestroyed;
	}
	
	@Override
	public Collection<BlockToFix<PrevBlockInfo>> getDestroyedBlocksToFix(Level level, List<PrevBlockInfo> allBlocks, 
			Vec3i center, int blockRange, Vec3 lookVec, Vec3 eyePosD, boolean resolve, boolean aimedOnly,
			Consumer<BlockPos> forgetOccupiedBlock) {
		allBlocks = allBlocks.stream()
				.filter(block -> block.state.isCollisionShapeFullBlock(level, block.pos)
						&& block.pos.distManhattan(center) <= blockRange
						&& block.misplaced.isEmpty())
				.sorted(Comparator.comparingInt(block -> distSqrInt(block.pos, center)))
				.toList();
		
		List<BlockPos> wallBlockPositions = new ArrayList<>();
		Collection<BlockPos> range = SPHERE.stream()
				.sorted(Comparator.comparingDouble(pos -> -Vec3.atCenterOf(pos).dot(lookVec)))
				.limit(25)
				.toList();
		BlockPos wallCenterPos = new BlockPos(MathUtil.closestIntVec(eyePosD.add(lookVec.scale(3))));
		for (BlockPos offset : range) {
			BlockPos blockPos = wallCenterPos.offset(offset);
			if (isBlockFree(level, blockPos)) {
				wallBlockPositions.add(blockPos);
			}
		}
		
		boolean clientSide = level.isClientSide();
		List<BlockToFix<PrevBlockInfo>> blocksToRestore = new ArrayList<>();

		int i = 0;
		for (PrevBlockInfo block : allBlocks) {
			if (i >= wallBlockPositions.size()) break;
			
			BlockPos targetPos = wallBlockPositions.get(i);
			BlockToFix<PrevBlockInfo> blockToFix = null;
			
			if (!restorationExclude(block, targetPos, level)) {
				if (!canBeADestroyedBlock(level, block.pos)) {
					if (!clientSide) {
						forgetOccupiedBlock.accept(block.pos);
					}
				}
				else {
					BlockPlaceCheck canPlace = blockCanBePlaced(level, targetPos, block.state);
					if (canPlace.canPlace) {
						blockToFix = new BlockToFix<>(block);
						blockToFix.targetPos = targetPos;
					}
				}
			}
			
			if (blockToFix != null) {
				blocksToRestore.add(blockToFix);
				i++;
			}
		}
		
		return blocksToRestore;
	}
	
	// why does Vec3i#distSqr(Vec3i) cast to double
	public static int distSqrInt(Vec3i vec1, Vec3i vec2) {
		int dx = vec1.getX() - vec2.getX();
		int dy = vec1.getY() - vec2.getY();
		int dz = vec1.getZ() - vec2.getZ();
		return dx * dx + dy * dy + dz * dz;
	}



	static Set<BlockPos> SPHERE = Util.make(new HashSet<>(), set -> {
		makeSphere(set, 3, 3, 3, false);
	});

	// Taken from WorldEdit by EngineHub (GNU GPL v3)
	// https://github.com/EngineHub/WorldEdit/blob/version/7.4.x/worldedit-core/src/main/java/com/sk89q/worldedit/EditSession.java#L1929
	public static void makeSphere(Collection<BlockPos> target, double radiusX, double radiusY, double radiusZ, boolean filled) {
		radiusX += 0.5;
		radiusY += 0.5;
		radiusZ += 0.5;

		final double invRadiusX = 1 / radiusX;
		final double invRadiusY = 1 / radiusY;
		final double invRadiusZ = 1 / radiusZ;

		final int ceilRadiusX = (int) Math.ceil(radiusX);
		final int ceilRadiusY = (int) Math.ceil(radiusY);
		final int ceilRadiusZ = (int) Math.ceil(radiusZ);

		double nextXn = 0;
		forX: for (int x = 0; x <= ceilRadiusX; ++x) {
			final double xn = nextXn;
			nextXn = (x + 1) * invRadiusX;
			double nextYn = 0;
			forY: for (int y = 0; y <= ceilRadiusY; ++y) {
				final double yn = nextYn;
				nextYn = (y + 1) * invRadiusY;
				double nextZn = 0;
				forZ: for (int z = 0; z <= ceilRadiusZ; ++z) {
					final double zn = nextZn;
					nextZn = (z + 1) * invRadiusZ;

					double distanceSq = lengthSq(xn, yn, zn);
					if (distanceSq > 1) {
						if (z == 0) {
							if (y == 0) {
								break forX;
							}
							break forY;
						}
						break forZ;
					}

					if (!filled) {
						if (lengthSq(nextXn, yn, zn) <= 1 && lengthSq(xn, nextYn, zn) <= 1 && lengthSq(xn, yn, nextZn) <= 1) {
							continue;
						}
					}

					target.add(new BlockPos( x,  y,  z));
					target.add(new BlockPos(-x,  y,  z));
					target.add(new BlockPos( x, -y,  z));
					target.add(new BlockPos( x,  y, -z));
					target.add(new BlockPos(-x, -y,  z));
					target.add(new BlockPos( x, -y, -z));
					target.add(new BlockPos(-x,  y, -z));
					target.add(new BlockPos(-x, -y, -z));
				}
			}
		}
	}

	private static double lengthSq(double x, double y, double z) {
		return (x * x) + (y * y) + (z * z);
	}

}
