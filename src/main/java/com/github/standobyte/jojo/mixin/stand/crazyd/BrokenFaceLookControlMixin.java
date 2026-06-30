package com.github.standobyte.jojo.mixin.stand.crazyd;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.github.standobyte.jojo.init.ModStatusEffects;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.LookControl;

@Mixin(LookControl.class)
public class BrokenFaceLookControlMixin {
	@Shadow @Final protected Mob mob;

	@ModifyVariable(method = "setLookAt(DDDFF)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	public float slowerMobHeadTurn(float deltaYaw) {
		if (mob.hasEffect(ModStatusEffects.MISHEALED_FACE)) {
			deltaYaw *= 0.1f;
		}
		return deltaYaw;
	}
}
