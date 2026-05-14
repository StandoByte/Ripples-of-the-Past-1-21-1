package com.github.standobyte.jojo.util.objects_mc;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public class ItemStackCountMap {
	private Object2IntMap<ItemStack> count = new Object2IntArrayMap<>();
	
	public int getCount(ItemStack item) {
		var iter = this.count.object2IntEntrySet().iterator();
		while (iter.hasNext()) {
			var entry = iter.next();
			if (ItemStack.isSameItemSameComponents(entry.getKey(), item)) {
				return entry.getIntValue();
			}
		}
		
		return 0;
	}
	
	public void add(ItemStack item, int count) {
		if (item.isEmpty()) return;
		
		var iter = this.count.object2IntEntrySet().iterator();
		while (iter.hasNext()) {
			var entry = iter.next();
			ItemStack key = entry.getKey();
			if (ItemStack.isSameItemSameComponents(key, item)) {
				this.count.put(key, entry.getIntValue() + count);
				return;
			}
		}
		
		this.count.put(item.copyWithCount(1), count);
	}
	
	public void add(ItemStack item) {
		add(item, item.getCount());
	}
	
	public void countAll(Container inventory) {
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack item = inventory.getItem(i);
			add(item);
		}
	}
	
	public boolean deduct(ItemStack item, int count) {
		if (item.isEmpty()) throw new IllegalArgumentException();
		
		var iter = this.count.object2IntEntrySet().iterator();
		while (iter.hasNext()) {
			var entry = iter.next();
			ItemStack key = entry.getKey();
			if (ItemStack.isSameItemSameComponents(key, item)) {
				int itemCountVal = entry.getIntValue();
				if (itemCountVal >= count) {
					this.count.put(key, itemCountVal - count);
					return true;
				}
				else {
					return false;
				}
			}
		}
		
		return false;
	}
	
	public List<ItemStack> toItemStacks() {
		List<ItemStack> items = new ArrayList<>(count.size());
		for (var entry : count.object2IntEntrySet()) {
			items.add(entry.getKey().copyWithCount(entry.getIntValue()));
		}
		return items;
	}
	
	public boolean isEmpty() {
		return count.isEmpty();
	}
	
	public void clear() {
		count.clear();
	}
	
}
