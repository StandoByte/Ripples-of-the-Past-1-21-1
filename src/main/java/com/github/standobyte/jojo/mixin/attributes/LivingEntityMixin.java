package com.github.standobyte.jojo.mixin.attributes;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojo.init.ModEntityAttributes;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Level;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {
	
	public LivingEntityMixin(EntityType<?> entityType, Level level) {
		super(entityType, level);
	}

	
	@Shadow public abstract double getAttributeValue(Holder<Attribute> attribute);
	

	@Unique private boolean prevCanSprint;
	
	@Shadow public abstract void setSprinting(boolean value);
	
	@Inject(method = "tick", at = @At("HEAD"))
	public void onTick(CallbackInfo ci) {
		boolean canSprint = getAttributeValue(ModEntityAttributes.CAN_SPRINT) > 0;
		if (!canSprint && prevCanSprint) {
			setSprinting(false);
		}
		prevCanSprint = canSprint;
	}
	
	@Inject(method = "setSprinting", at = @At("HEAD"), cancellable = true)
	public void cancelSetSprinting(boolean value, CallbackInfo ci) {
		if (!prevCanSprint) {
			ci.cancel();
		}
	}
	
}
