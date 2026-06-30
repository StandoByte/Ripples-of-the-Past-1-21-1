package com.github.standobyte.jojo.mixin.stand.crazyd;

import java.util.HashSet;
import java.util.Set;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.github.standobyte.jojo.init.ModStatusEffects;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.phys.Vec3;

@Mixin(PathNavigation.class)
public class BrokenFacePathNavigationMixin {
	@Shadow @Final private Mob mob;
	
	@ModifyVariable(method = "createPath("
			+ "Ljava/util/Set;"
			+ "IZIF)"
			+ "Lnet/minecraft/world/level/pathfinder/Path;", at = @At("HEAD"), argsOnly = true, require = 1)
	public Set<BlockPos> discardTargetsOutsideOfFOV(Set<BlockPos> targetPositions) {
		LivingEntity mob = this.mob;
		if (mob != null && mob.hasEffect(ModStatusEffects.MISHEALED_FACE)) {
			Set<BlockPos> set = new HashSet<>();
			for (BlockPos target : targetPositions) {
				if (isValidTarget(target, mob)) {
					set.add(target);
				}
			}
			return set;
		}
		return targetPositions;
	}
	
	@Unique	private static boolean isValidTarget(BlockPos target, LivingEntity mob) {
		Vec3 nodeVec = new Vec3(
				target.getX() - mob.position().x, 
				0, 
				target.getZ() - mob.position().z).normalize();
		Vec3 lookVec = mob.calculateViewVector(0, mob.getYRot());
		return nodeVec.dot(lookVec) >= 0.866;
	}
}
