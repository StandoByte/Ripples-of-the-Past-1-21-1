package com.github.standobyte.jojo.mixin.stand.crazyd;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft.UncraftHandler;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.RecipeManager;

@Mixin(RecipeManager.class)
public class OnRecipeUpdate {
	@Shadow @Final private HolderLookup.Provider registries;

	@Inject(method = "apply", at = @At("TAIL"))
	public void onServer(CallbackInfo ci) {
		UncraftHandler._server.reInit((RecipeManager) (Object) this, registries);
	}

	@Inject(method = "replaceRecipes", at = @At("TAIL"))
	public void onClient(CallbackInfo ci) {
		UncraftHandler._client.reInit((RecipeManager) (Object) this, registries);
	}

}
