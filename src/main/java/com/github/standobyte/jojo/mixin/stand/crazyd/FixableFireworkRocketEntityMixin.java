package com.github.standobyte.jojo.mixin.stand.crazyd;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity.FixableEntityType;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(FireworkRocketEntity.class)
public abstract class FixableFireworkRocketEntityMixin extends Projectile implements ItemSupplier {

	public FixableFireworkRocketEntityMixin(EntityType<? extends FireworkRocketEntity> entityType, Level level) {
		super(entityType, level);
	}

	@Inject(method = "explode", at = @At(value = "HEAD"))
	public void onFireworkBroken(CallbackInfo ci) {
		CrazyDBrokenFixableEntity fixableFirework = new CrazyDBrokenFixableEntity(FixableEntityType.FIREWORK_ROCKET, level());
		fixableFirework.initItem(this.getItem().copyWithCount(1));
		Vec3 pos = Vec3.atBottomCenterOf(this.blockPosition());
		fixableFirework.setPos(pos.x, pos.y, pos.z);
		level().addFreshEntity(fixableFirework);
	}
	
}
