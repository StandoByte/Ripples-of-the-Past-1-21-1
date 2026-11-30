package com.github.standobyte.jojo.mixin.stand.crazyd;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity.FixableEntityType;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

@Mixin(LargeFireball.class)
public abstract class FixableLargeFireballMixin extends Fireball {

	public FixableLargeFireballMixin(EntityType<? extends LargeFireball> entityType, Level level) {
		super(entityType, level);
	}

	@Inject(method = "onHit", at = @At(value = "INVOKE", target = "discard"))
	public void onFireballExplode(HitResult result, CallbackInfo ci) {
		CrazyDBrokenFixableEntity fixableFireball = new CrazyDBrokenFixableEntity(FixableEntityType.GHAST_FIREBALL, level());
		ItemStack dummyItemForModelRendering = new ItemStack(Items.FIRE_CHARGE);
		fixableFireball.initItem(dummyItemForModelRendering);
		Vec3 pos = Vec3.atBottomCenterOf(this.blockPosition());
		fixableFireball.setPos(pos.x, pos.y, pos.z);
		level().addFreshEntity(fixableFireball);
	}
	
}
