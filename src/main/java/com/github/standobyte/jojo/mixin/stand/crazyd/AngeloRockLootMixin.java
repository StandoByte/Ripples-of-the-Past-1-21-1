package com.github.standobyte.jojo.mixin.stand.crazyd;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDAngeloRockEntity;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

@Mixin(EnchantmentHelper.class)
public class AngeloRockLootMixin {

	@Inject(method = "getEnchantmentLevel", at = @At("HEAD"), cancellable = true)
	private static void getFortuneInsteadOfLooting(Holder<Enchantment> enchantment, LivingEntity entity, CallbackInfoReturnable<Integer> ci) {
		if (enchantment.is(Enchantments.LOOTING)) {
			int changed = CrazyDAngeloRockEntity.changeLootingViaMixin(enchantment, entity);
			if (changed >= 0) {
				ci.setReturnValue(changed);
			}
		}
	}
}
