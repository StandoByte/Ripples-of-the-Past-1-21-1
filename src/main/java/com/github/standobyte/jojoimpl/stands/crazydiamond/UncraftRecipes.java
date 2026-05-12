package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.util.objects_java.ObjectWrapper;

import net.minecraft.Util;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid = JojoMod.MOD_ID)
public class UncraftRecipes {
	private static UncraftRecipes server;
	private static UncraftRecipes client;
	
	// lazy init, because otherwise the recipe ingredients get filled with barrier items :skull:
	public static UncraftRecipes get(Level level) {
		if (level.isClientSide()) {
			if (client == null) {
				client = new UncraftRecipes();
				client.fill(level.getRecipeManager(), level.registryAccess());
			}
			return client;
		}
		else {
			if (server == null) {
				server = new UncraftRecipes();
				server.fill(level.getRecipeManager(), level.registryAccess());
			}
			return server;
		}
	}
	
	public static void clear(boolean clientSide) {
		if (clientSide)	client = null;
		else			server = null;
	}
	
	protected Map<Item, List<RecipeData>> cachedRecipes = new HashMap<>();

	// TODO ban items present in blasting recipes
	// TODO other types of recipes (cooking, stonecuttins, smithing)
	// TODO revert brewing recipes
	// TODO revert nbt recipes (including netherite armor)
	// TODO clear Items.FILLED_MAP - free up the map id
	public void fill(RecipeManager recipeManager, HolderLookup.Provider trims) {
		for (RecipeHolder<SmithingRecipe> recipeHolder : recipeManager.getAllRecipesFor(RecipeType.SMITHING)) {
			addRecipe(recipeHolder.value(), trims);
		}
		for (RecipeHolder<SmeltingRecipe> recipeHolder : recipeManager.getAllRecipesFor(RecipeType.SMELTING)) {
			addRecipe(recipeHolder.value(), trims);
		}
		for (RecipeHolder<StonecutterRecipe> recipeHolder : recipeManager.getAllRecipesFor(RecipeType.STONECUTTING)) {
			addRecipe(recipeHolder.value(), trims);
		}
		for (RecipeHolder<CraftingRecipe> recipeHolder : recipeManager.getAllRecipesFor(RecipeType.CRAFTING)) {
			CraftingRecipe recipe = recipeHolder.value();
			ItemStack result = recipe.getResultItem(trims);
			ResourceLocation resultId = result.getItemHolder().getKey().location();
			
			boolean addRecipe = !fixDyedWoolRecipe(recipe, result, resultId);
			
			if (addRecipe) {
				addRecipe(recipe, trims);
			}
		}
		
		cachedRecipes.put(Items.ENCHANTED_BOOK, Util.make(new ArrayList<>(), list -> {
			list.add(new RecipeData(Collections.singletonList(Ingredient.of(Items.BOOK)), 1));
		}));
	}
	
	public static record RecipeData(List<Ingredient> ingredients, int resultCount) {}
	
	
	@Nullable
	public RecipeData get(ItemStack targetStack, RandomSource random, Level tmp1) {
		WrittenBookContent writtenBookContent = targetStack.get(DataComponents.WRITTEN_BOOK_CONTENT);
		if (writtenBookContent != null) {
			ItemStack writableBook = new ItemStack(Items.WRITABLE_BOOK);
			writableBook.applyComponents(targetStack.getComponents());
			writableBook.remove(DataComponents.WRITTEN_BOOK_CONTENT);
			writableBook.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
			return new RecipeData(Collections.singletonList(Ingredient.of(writableBook)), 1);
		}
		
		List<RecipeData> recipes = cachedRecipes.get(targetStack.getItem());
		if (recipes != null) {
			recipes = recipes.stream()
					.filter(recipe -> recipe.resultCount <= targetStack.getCount())
					.toList();
			if (!recipes.isEmpty()) {
				return recipes.get(random.nextInt(recipes.size()));
			}
		}
		
		return null;
	}
	
	public boolean exists(ItemStack targetStack) {
		WrittenBookContent writtenBookContent = targetStack.get(DataComponents.WRITTEN_BOOK_CONTENT);
		if (writtenBookContent != null) {
			return true;
		}
		
		List<RecipeData> recipes = cachedRecipes.get(targetStack.getItem());
		return recipes != null && recipes.stream().anyMatch(recipe -> recipe.resultCount <= targetStack.getCount());
	}
	
	
	public void addRecipe(Recipe<?> recipe, HolderLookup.Provider trims) {
		ItemStack result = recipe.getResultItem(trims);
		List<Ingredient> ingredients = recipe.getIngredients();
		addRecipe(result, ingredients);
	}
	
	public void addRecipe(ItemStack resultItem, List<Ingredient> ingredients) {
		RecipeData recipeData = new RecipeData(ingredients, resultItem.getCount());
		List<RecipeData> itemRecipes = cachedRecipes.computeIfAbsent(resultItem.getItem(), __ -> new ArrayList<>());
		itemRecipes.add(recipeData);
	}
	
	protected boolean fixDyedWoolRecipe(CraftingRecipe recipe, ItemStack result, ResourceLocation resultId) {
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
						addRecipe(result, ingrNew);
					}
					return true;
				}
			}
		}
		
		return false;
	}
	static record OtherColoredWool(Ingredient allWools, ItemStack whiteWool) {}
	
	
	@SubscribeEvent
	public static void clearServer(ServerStoppedEvent event) {
		UncraftRecipes.server = null;
	}
	
}
