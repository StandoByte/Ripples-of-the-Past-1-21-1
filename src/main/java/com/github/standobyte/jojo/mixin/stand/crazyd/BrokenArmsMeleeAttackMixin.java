package com.github.standobyte.jojo.mixin.stand.crazyd;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojo.init.ModStatusEffects;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.subsystems.target.HitResultUtil;
import com.github.standobyte.jojo.subsystems.target.ActionTarget.TargetType;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

@Mixin(MeleeAttackGoal.class)
public abstract class BrokenArmsMeleeAttackMixin {
	@Shadow @Final protected PathfinderMob mob;
	@Unique private int delayedAttackTimer = 0;
	@Unique private boolean isDoingDelayedAttack = false;

	@Shadow protected abstract void resetAttackCooldown();
	@Shadow protected abstract void checkAndPerformAttack(LivingEntity target);

	@Inject(method = "checkAndPerformAttack", at = @At(
			value = "INVOKE", 
			target = "Lnet/minecraft/world/entity/ai/goal/MeleeAttackGoal;resetAttackCooldown()V"),
			cancellable = true)
	public void onTryAttack(LivingEntity target, CallbackInfo ci) {
		if (!isDoingDelayedAttack) {
			if (delayedAttackTimer > 0) {
				ci.cancel();
			}
			if (mob.hasEffect(ModStatusEffects.MISHEALED_ARMS)) {
				this.mob.swing(InteractionHand.MAIN_HAND);
				delayedAttackTimer = 20;
				ci.cancel();
			}
		}
	}

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	public void tickDelayedAttack(CallbackInfo ci) {
		if (delayedAttackTimer > 0) {
			if (--delayedAttackTimer == 0) {
				ActionTarget target = HitResultUtil.clipEntityLook(mob, e -> e != mob, 0);
				if (target.getType() == TargetType.ENTITY && target.getEntity() instanceof LivingEntity livingTarget) {
					isDoingDelayedAttack = true;
					checkAndPerformAttack(livingTarget);
					isDoingDelayedAttack = false;
				}
				resetAttackCooldown();
			}
			ci.cancel();
		}
	}
}
