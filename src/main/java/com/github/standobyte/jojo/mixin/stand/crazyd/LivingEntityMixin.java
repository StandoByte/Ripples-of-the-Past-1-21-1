package com.github.standobyte.jojo.mixin.stand.crazyd;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.github.standobyte.jojo.init.ModStatusEffects;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

	@Shadow public abstract boolean hasEffect(Holder<MobEffect> effect);
	
	@Inject(method = "getCurrentSwingDuration", at = @At("HEAD"), cancellable = true)
	public void aaaaaaaaaaaaaaaaaaaaaaaaaaAAAAAAAAAAAAAA(CallbackInfoReturnable<Integer> ci) {
		if (this.hasEffect(ModStatusEffects.MISHEALED_ARMS)) {
			ci.setReturnValue(40);
		}
	}
}
