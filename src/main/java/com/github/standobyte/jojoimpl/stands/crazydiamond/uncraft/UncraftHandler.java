package com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.jetbrains.annotations.ApiStatus;

import com.github.standobyte.jojo.core.JojoMod;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.RecipeManager;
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
			AddRecipes.init(uncraftRecipes, recipeManager, trims);
		}
	}
	
	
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
