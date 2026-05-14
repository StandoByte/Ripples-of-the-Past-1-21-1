package com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft;

import java.util.ArrayList;
import java.util.List;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.util.functions.ItemUtil;
import com.github.standobyte.jojo.util.objects_mc.ItemStackCountMap;
import com.github.standobyte.jojo.util.random_mc_helpers.PickTreeVariantFromBiome;
import com.github.standobyte.jojo.util.random_mc_helpers.PickTreeVariantFromBiome.TreeVariant;
import com.mojang.datafixers.util.Pair;

import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;

public class UncraftInstance {
	protected UncraftRecipe recipe;
	protected ItemStack targetStack;
	
	public List<ItemStack> bucketsToShrink;
	public List<Pair<UncraftIngredient, List<ItemStack>>> ingredientsResolved = new ArrayList<>();

	public UncraftInstance(UncraftRecipe recipe, ItemStack targetStack) {
		this.recipe = recipe;
		this.targetStack = targetStack;
	}
	
	static ItemStackCountMap reusedItemCounter = new ItemStackCountMap();
	public boolean checkIsValid(Container inventory) {
		if (targetStack.getCount() < recipe.resultCount) {
			return false;
		}

		// find fitting remainder items, e.g. 3 empty buckets for milk
		boolean countedItems = false;
		for (UncraftIngredient ingr : recipe.ingredients) {
			List<ItemStack> ingrVariants = null;
			
			if (ingr.fromRemainder != null) {
				if (!countedItems) {
					if (inventory == null) {
						return false;
					}
					reusedItemCounter.clear();
					reusedItemCounter.countAll(inventory);
					countedItems = true;
				}
				
				for (var remainderVariantEntry : ingr.fromRemainder.entrySet()) {
					ItemStack remainder = remainderVariantEntry.getKey();
					if (reusedItemCounter.deduct(remainder, remainder.getCount())) {
						ingrVariants = remainderVariantEntry.getValue();
						
						if (bucketsToShrink == null) bucketsToShrink = new ArrayList<>();
						bucketsToShrink.add(remainder);
						ingredientsResolved.add(Pair.of(ingr, ingrVariants));
						break;
					}
				}
			}
			
			if (ingrVariants == null && ingr.noRemainder != null) {
				ingrVariants = ingr.noRemainder;
				ingredientsResolved.add(Pair.of(ingr, ingrVariants));
			}
			
			if (ingrVariants == null) {
				return false;
			}
		}
		
		return true;
	}
	
	public void doItemPermutations(RandomSource random, LivingEntity user, Container inventory) {
		targetStack.shrink(recipe.resultCount);
		
		if (bucketsToShrink != null && inventory != null) {
			for (ItemStack item : bucketsToShrink) {
				ItemUtil.shrinkItems(inventory, item, item.getCount());
			}
		}
		
		Holder<Biome> biome = null;
		for (var ingredient : this.ingredientsResolved) {
			List<ItemStack> itemVariants = ingredient.getSecond();
			if (itemVariants != null && itemVariants.size() > 0) {
				UncraftIngredient recipeIngr = ingredient.getFirst();
				ItemStack pickedItem = ItemStack.EMPTY;
				if (recipeIngr.isWoodenItemTag) {
					if (biome == null) biome = user.level().getBiome(user.blockPosition());
					
					TreeVariant treeVariant = PickTreeVariantFromBiome.pick(biome, random);
					if (treeVariant != null) {
						pickedItem = treeVariant.pickForUncraft(itemVariants);
					}
				}
				if (pickedItem.isEmpty()) {
					pickedItem = itemVariants.get(random.nextInt(itemVariants.size()));
				}
				if (!pickedItem.isEmpty()) {
					ItemUtil.giveItemTo(user, pickedItem.copy(), true);
				}
			}
		}
	}
}
