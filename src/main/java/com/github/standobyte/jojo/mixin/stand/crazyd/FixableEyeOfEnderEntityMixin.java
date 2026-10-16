package com.github.standobyte.jojo.mixin.stand.crazyd;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity.FixableEntityType;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(EyeOfEnder.class)
public abstract class FixableEyeOfEnderEntityMixin extends Entity implements ItemSupplier {

	public FixableEyeOfEnderEntityMixin(EntityType<?> entityType, Level level) {
		super(entityType, level);
	}

	@Inject(method = "tick", at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;levelEvent(ILnet/minecraft/core/BlockPos;I)V"))
	public void onEyeOfEnderBroken(CallbackInfo ci) {
		CrazyDBrokenFixableEntity fixableEyeOfEnder = new CrazyDBrokenFixableEntity(FixableEntityType.EYE_OF_ENDER, level());
		fixableEyeOfEnder.initItem(this.getItem().copyWithCount(1));
		Vec3 pos = Vec3.atBottomCenterOf(this.blockPosition());
		fixableEyeOfEnder.setPos(pos.x, pos.y, pos.z);
		level().addFreshEntity(fixableEyeOfEnder);
	}
	
}
