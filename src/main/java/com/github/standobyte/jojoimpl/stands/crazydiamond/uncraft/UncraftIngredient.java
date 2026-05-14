package com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public class UncraftIngredient {
	@Nullable public List<ItemStack> noRemainder;
	@Nullable public Map<ItemStack, List<ItemStack>> fromRemainder;
	
	public UncraftIngredient(List<ItemStack> noRemainder, Map<ItemStack, List<ItemStack>> fromRemainder) {
		this.noRemainder = noRemainder;
		this.fromRemainder = fromRemainder;
	}
	
	public UncraftIngredient(Item item) {
		this(new ItemStack(item));
	}
	
	public UncraftIngredient(ItemStack item) {
		this(Collections.singletonList(item), null);
	}
	
	@Nullable
	public static UncraftIngredient fromVanilla(Ingredient ingredient) {
		ItemStack[] ingrItems = ingredient.getItems();
		if (ingrItems.length == 0) return null;
		
		List<ItemStack> noRemainder = null;
		Map<ItemStack, List<ItemStack>> withRemainder = null;
		
		for (ItemStack ingrItem : ingrItems) {
			ItemStack remainder = ingrItem.getCraftingRemainingItem();
			if (!remainder.isEmpty()) {
				if (withRemainder == null) withRemainder = new HashMap<>();
				
				List<ItemStack> ingrVariants = null;
				var iter = withRemainder.entrySet().iterator();
				while (iter.hasNext()) {
					var entry = iter.next();
					if (ItemStack.isSameItemSameComponents(entry.getKey(), remainder)) {
						ingrVariants = entry.getValue();
						break;
					}
				}
				if (ingrVariants == null) {
					ingrVariants = new ArrayList<>();
					withRemainder.put(remainder, ingrVariants);
				}
				ingrVariants.add(ingrItem);
			}
			else {
				if (noRemainder == null) noRemainder = new ArrayList<>();
				
				noRemainder.add(ingrItem);
			}
		}
		
		return new UncraftIngredient(noRemainder, withRemainder);
	}
	
}
