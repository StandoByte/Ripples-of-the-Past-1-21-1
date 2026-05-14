package com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public class UncraftIngredient {
	@Nullable public List<ItemStack> noRemainder;
	@Nullable public Map<ItemStack, List<ItemStack>> fromRemainder;
	public boolean isWoodenItemTag = false;
	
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
		
		UncraftIngredient res = new UncraftIngredient(noRemainder, withRemainder);
		
		if (!ingredient.isCustom()) {
			Ingredient.Value[] values = ingredient.getValues();
			if (values.length == 1 && values[0] instanceof Ingredient.TagValue tagValue) {
				TagKey<Item> tag = tagValue.tag();
				if (
						tag == ItemTags.LOGS ||
						tag == ItemTags.PLANKS ||
						tag == ItemTags.WOODEN_SLABS ||
						tag == ItemTags.WOODEN_BUTTONS ||
						tag == ItemTags.WOODEN_DOORS ||
						tag == ItemTags.WOODEN_STAIRS ||
						tag == ItemTags.WOODEN_FENCES ||
						tag == ItemTags.FENCE_GATES || 
						tag == ItemTags.WOODEN_PRESSURE_PLATES || 
						tag == ItemTags.WOODEN_TRAPDOORS || 
						tag == ItemTags.SAPLINGS || 
						tag == ItemTags.LEAVES || 
						tag == ItemTags.SIGNS || 
						tag == ItemTags.HANGING_SIGNS) {
					res.isWoodenItemTag = true;
				}
			}
		}
		
		return res;
	}
	
}
