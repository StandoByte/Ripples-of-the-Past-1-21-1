package com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.github.standobyte.jojo.util.objects_java.ObjectWrapper;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;

public class AddRecipes {

	// FIXME ban items present in blasting recipes
	// TODO revert brewing recipes
	// TODO revert nbt recipes (including netherite armor & armor trims)
	// TODO clear Items.FILLED_MAP - free up the map id
	public static void init(Map<Item, List<UncraftRecipe>> target, RecipeManager recipeManager, HolderLookup.Provider trims) {
//		for (RecipeHolder<SmithingRecipe> recipeHolder : recipeManager.getAllRecipesFor(RecipeType.SMITHING)) {
//			addRecipe(target, recipeHolder.value(), trims);
//		}
		for (RecipeHolder<SmeltingRecipe> recipeHolder : recipeManager.getAllRecipesFor(RecipeType.SMELTING)) {
			addRecipe(target, recipeHolder.value(), trims);
		}
		for (RecipeHolder<StonecutterRecipe> recipeHolder : recipeManager.getAllRecipesFor(RecipeType.STONECUTTING)) {
			addRecipe(target, recipeHolder.value(), trims);
		}
		for (RecipeHolder<CraftingRecipe> recipeHolder : recipeManager.getAllRecipesFor(RecipeType.CRAFTING)) {
			CraftingRecipe recipe = recipeHolder.value();
			ItemStack result = recipe.getResultItem(trims);
			ResourceLocation resultId = result.getItemHolder().getKey().location();
			
			boolean addRecipe = !fixDyedWoolRecipe(target, recipe, result, resultId);
			
			if (addRecipe) {
				addRecipe(target, recipe, trims);
			}
		}
		
		target.put(Items.ENCHANTED_BOOK, Collections.singletonList(new UncraftRecipe(
				Collections.singletonList(new UncraftIngredient(Items.BOOK)), 1)));
	}
	
	public static void addRecipe(Map<Item, List<UncraftRecipe>> target, Recipe<?> recipe, HolderLookup.Provider trims) {
		ItemStack result = recipe.getResultItem(trims);
		List<Ingredient> ingredients = recipe.getIngredients();
		addRecipe(target, result, ingredients);
	}
	
	public static void addRecipe(Map<Item, List<UncraftRecipe>> target, ItemStack resultItem, List<Ingredient> recipeIngredients) {
		List<UncraftIngredient> ingredients = recipeIngredients.stream()
				.map(UncraftIngredient::fromVanilla)
				.filter(Objects::nonNull)
				.toList();
		UncraftRecipe recipeData = new UncraftRecipe(ingredients, resultItem.getCount());
		List<UncraftRecipe> itemRecipes = target.computeIfAbsent(resultItem.getItem(), __ -> new ArrayList<>());
		itemRecipes.add(recipeData);
	}
	
	protected static boolean fixDyedWoolRecipe(Map<Item, List<UncraftRecipe>> target, CraftingRecipe recipe, ItemStack result, ResourceLocation resultId) {
		String resultName = resultId.getPath();
		for (DyeColor resultColor : DyeColor.values()) {
			String colorName = resultColor.getName();
			if (resultName.startsWith(colorName)) {
				String itemNameNoColor = resultName.substring(colorName.length());
				List<Ingredient> ingredients = recipe.getIngredients();
				OtherColoredWool otherColoredWool = ingredients.stream()
						.map(ingr -> {
							ObjectWrapper<ItemStack> whiteWool = new ObjectWrapper<>(null);
							ItemStack[] ingrItems = ingr.getItems();
							if (ingrItems.length == 15 && Arrays.stream(ingrItems).allMatch(item -> {
								ResourceLocation ingrItemId = item.getItemHolder().getKey().location();
								String ingrName = ingrItemId.getPath();
								if (ingrItemId.getNamespace().equals(resultId.getNamespace())
										&& ingrName.endsWith(itemNameNoColor)) {
									if (resultColor != DyeColor.WHITE && ingrName.startsWith("white_")) {
										whiteWool.set(item);
									}
									return true;
								}
								return false;
							})) {
								if (resultColor == DyeColor.WHITE || whiteWool.get() != null) {
									return new OtherColoredWool(ingr, whiteWool.get());
								}
							}
							return (OtherColoredWool) null;
						})
						.filter(Objects::nonNull)
						.findAny().orElse(null);
				if (otherColoredWool != null) {
					if (resultColor != DyeColor.WHITE) {
						// manually creating a recipe with white wool only
						List<Ingredient> ingrNew = new ArrayList<>(ingredients.size());
						for (Ingredient ingr : ingredients) {
							if (ingr == otherColoredWool.allWools) {
								ingrNew.add(Ingredient.of(otherColoredWool.whiteWool));
							}
							else {
								ingrNew.add(ingr);
							}
						}
						addRecipe(target, result, ingrNew);
					}
					return true;
				}
			}
		}
		
		return false;
	}
	static record OtherColoredWool(Ingredient allWools, ItemStack whiteWool) {}
	
}
