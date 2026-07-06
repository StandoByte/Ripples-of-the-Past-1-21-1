package com.github.standobyte.jojoimpl.stands.crazydiamond;

import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffect;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracker;
import com.github.standobyte.jojo.subsystems.itemtracking.ItemTracking;
import com.github.standobyte.jojo.subsystems.itemtracking.KnownItemState;
import com.github.standobyte.jojo.util.functions.NBTUtil;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * The difference from CrazyDLeaveObjectPunchEffect is that, 
 * that effect is for the process of healing the target's wound and leaving the item inside, and involves Crazy Diamond,
 * while this one is for the continuous effect of the item inside (doesn't need the Crazy Diamond user to stay alive)
 */
public class CrazyDLeftIndigestibleObjectEffect extends EntityCustomEffect {
	private ItemStack insertedItem = ItemStack.EMPTY;

	public CrazyDLeftIndigestibleObjectEffect(EntityCustomEffectType<?> effectType) {
		super(effectType);
	}
	
	public void setItem(ItemStack item) {
		this.insertedItem = item;
		
		ItemTracker itemTracker = ItemTracking.getItemTracker(insertedItem, level);
		if (itemTracker != null) {
			itemTracker.setAtEntity(insertedItem, entity.getId(), level, 
					KnownItemState.ENTITY_HAS_ITEM, id -> !this.isStopped());
		}
	}

	@Override
	protected void start() {}
	
	@Override
	protected void tick() {
		if (!level.isClientSide()) {
			if (insertedItem.isEmpty()) { // e.g. if it was used as an anchor block and was restored
				remove();
				return;
			}
			
			// tmp
			if (tickCount >= 300) {
				remove();
			}
		}
	}

	@Override
	protected void stop() {}

	@Override
	protected void writeAdditionalSaveData(CompoundTag nbt, HolderLookup.Provider registries) {
		super.writeAdditionalSaveData(nbt);
		if (!insertedItem.isEmpty()) {
			nbt.put("Item", insertedItem.save(registries));
		} 
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag nbt, HolderLookup.Provider registries) {
		super.readAdditionalSaveData(nbt);
		insertedItem = NBTUtil.getCompoundOptional(nbt, "Item").map(
				itemNbt -> ItemStack.parseOptional(registries, itemNbt))
				.orElse(ItemStack.EMPTY);
	}

}
