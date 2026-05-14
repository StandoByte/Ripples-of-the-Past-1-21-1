package com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.annotation.Nullable;

import org.jetbrains.annotations.ApiStatus;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.util.objects_java.ObjectWrapper;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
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
public class UncraftHandler {
	private RecipeManager recipeManager;
	private HolderLookup.Provider trims;
	private Map<Item, List<UncraftRecipe>> uncraftRecipes = new HashMap<>();

	public List<UncraftInstance> getFittingFor(ItemStack item, Container inventory) {
		WrittenBookContent writtenBookContent = item.get(DataComponents.WRITTEN_BOOK_CONTENT);
		if (writtenBookContent != null) {
			ItemStack writableBook = new ItemStack(Items.WRITABLE_BOOK);
			writableBook.applyComponents(item.getComponents());
			writableBook.remove(DataComponents.WRITTEN_BOOK_CONTENT);
			writableBook.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
			UncraftRecipe recipe = new UncraftRecipe(Collections.singletonList(
					new UncraftIngredient(writableBook)), 1);
			return Collections.singletonList(new UncraftInstance(recipe, item));
		}
		
		Item itemKey = item.getItem();
		List<UncraftRecipe> allUncrafts = uncraftRecipes.get(itemKey);
		if (allUncrafts == null) return Collections.emptyList();

		List<UncraftInstance> validUncrafts = new ArrayList<>(allUncrafts.size());
		for (UncraftRecipe recipe : allUncrafts) {
			UncraftInstance uncraft = new UncraftInstance(recipe, item);
			if (uncraft.checkIsValid(inventory)) {
				validUncrafts.add(uncraft);
			}
		}
		return validUncrafts;
	}

	@Nullable
	public UncraftInstance get(ItemStack targetStack, LivingEntity user, 
			Container playerInventory, RandomSource random) {
		List<UncraftInstance> recipes = getFittingFor(targetStack, playerInventory);
		if (recipes != null && !recipes.isEmpty()) {
			UncraftInstance selected;
			List<UncraftInstance> canFillBuckets = recipes.stream()
					.filter(instance -> instance.bucketsToShrink != null)
					.toList();
			if (!canFillBuckets.isEmpty()) {
				selected = canFillBuckets.get(random.nextInt(canFillBuckets.size()));
			}
			else {
				selected = recipes.get(random.nextInt(recipes.size()));
			}
			return selected;
		}
		
		return null;
	}

	
	// lazy init, because otherwise the recipe ingredients get filled with barrier items :skull:
	protected void lazyInitRecipes() {
		if (uncraftRecipes == null) {
			uncraftRecipes = new HashMap<>();

			// TODO ban items present in blasting recipes
			// TODO revert brewing recipes
			// TODO revert nbt recipes (including netherite armor)
			// TODO clear Items.FILLED_MAP - free up the map id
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
			
			uncraftRecipes.put(Items.ENCHANTED_BOOK, Collections.singletonList(new UncraftRecipe(
					Collections.singletonList(new UncraftIngredient(Items.BOOK)), 1)));
		}
	}
	
	public void addRecipe(Recipe<?> recipe, HolderLookup.Provider trims) {
		ItemStack result = recipe.getResultItem(trims);
		List<Ingredient> ingredients = recipe.getIngredients();
		addRecipe(result, ingredients);
	}
	
	public void addRecipe(ItemStack resultItem, List<Ingredient> recipeIngredients) {
		List<UncraftIngredient> ingredients = recipeIngredients.stream()
				.map(UncraftIngredient::fromVanilla)
				.filter(Objects::nonNull)
				.toList();
		UncraftRecipe recipeData = new UncraftRecipe(ingredients, resultItem.getCount());
		List<UncraftRecipe> itemRecipes = uncraftRecipes.computeIfAbsent(resultItem.getItem(), __ -> new ArrayList<>());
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
	
	
	
	public static UncraftHandler _server = new UncraftHandler();
	public static UncraftHandler _client = new UncraftHandler();
	public static UncraftHandler get(Level level) {
		UncraftHandler obj = level.isClientSide() ? _client : _server;
		obj.lazyInitRecipes();
		return obj;
	}


	
	@ApiStatus.Internal
	public void reInit(RecipeManager recipeManager, HolderLookup.Provider trims) {
		this.recipeManager = recipeManager;
		this.trims = trims;
		this.uncraftRecipes = null;
	}
	
	@SubscribeEvent
	public static void clearServer(ServerStoppedEvent event) {
		UncraftHandler._server.reInit(null, null);
	}
	
}
