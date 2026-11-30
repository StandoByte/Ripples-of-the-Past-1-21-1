package com.github.standobyte.jojo.mixin.stand.crazyd;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.init.ModItemDataComponents;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity.FixableEntityType;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(DragonFireball.class)
public abstract class FixableDragonFireballMixin extends AbstractHurtingProjectile {

	public FixableDragonFireballMixin(EntityType<? extends AbstractHurtingProjectile> entityType, Level level) {
		super(entityType, level);
	}

	// In wise words of LlamaLad7 - "ModifyArg often makes sense when you don't want to modify any args"
	@ModifyArg(method = "onHit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;addFreshEntity("
					+ "Lnet/minecraft/world/entity/Entity;)Z"))
	public Entity onHarmCloudSummon(Entity areaEffectCloudEntity) {
		CrazyDBrokenFixableEntity fixableFireball = new CrazyDBrokenFixableEntity(FixableEntityType.DRAGON_FIREBALL, level());
		ItemStack dummyItemForModelRendering = new ItemStack(Items.SNOWBALL);
		dummyItemForModelRendering.set(ModItemDataComponents.ITEM_MODEL, JojoMod.resLoc("dragon_fireball"));
		fixableFireball.initItem(dummyItemForModelRendering);
		Vec3 pos = areaEffectCloudEntity.position();
		fixableFireball.setPos(pos.x, pos.y, pos.z);
		fixableFireball.lingeringCloudEntity.setEntity(areaEffectCloudEntity);
		level().addFreshEntity(fixableFireball);
		
		return areaEffectCloudEntity;
	}
	
	
}
