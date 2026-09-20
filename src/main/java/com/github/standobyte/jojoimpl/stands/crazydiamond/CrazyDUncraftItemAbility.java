package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.Optional;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.client.input.AbilityInputState;
import com.github.standobyte.jojo.client.input.InputHandler;
import com.github.standobyte.jojo.powersystem.Power;
import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.AbilityType;
import com.github.standobyte.jojo.powersystem.ability.AbilityUsageGroup;
import com.github.standobyte.jojo.powersystem.ability.condition.ConditionCheck;
import com.github.standobyte.jojo.powersystem.entityaction.ActionPhase;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.entityaction.type.EntityActionType;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntityAbility;
import com.github.standobyte.jojo.util.functions_network.NetworkUtil;
import com.github.standobyte.jojo.util.objects_mc.ContainerSlotInput;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDRepairItemAbility.ItemRepairResult;
import com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft.UncraftInstance;
import com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft.UncraftHandler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CrazyDUncraftItemAbility extends StandEntityAbility {

	public CrazyDUncraftItemAbility(AbilityType<?> abilityType, AbilityId abilityId) {
		super(abilityType, abilityId, ItemUncraft::new);
		usageGroup = AbilityUsageGroup.INVENTORY;
		setButtonHoldPhase(ActionPhase.PERFORM);
	}

	@Override
	public AbilityInputState cl_abilityInputState(Power<?> context) {
		AbilityInputState state = AbilityInputState.init();
		state.setFlag(AbilityInputState.ONLY_IN_CONTAINER, true);
		return state;
	}

	@Override
	public void writeExtraInput(FriendlyByteBuf serverboundBuf, LivingEntity user, boolean isClientPlayer) {
		if (isClientPlayer) {
			ContainerSlotInput hoveredItem = ContainerSlotInput.cl_HoveredSlot();
			NetworkUtil.writeOptionally(hoveredItem, serverboundBuf, ContainerSlotInput.STREAM_CODEC);
		}
	}
	
	@Override
	public ConditionCheck checkSpecificConditions(Power<?> context) {
		Level level = context.getUser().level();
		if (level.isClientSide()) {
			Screen screen = Minecraft.getInstance().screen;
			if (screen instanceof AbstractContainerScreen invScreen) {
				boolean active = false;
				if (!InputHandler.inputsDisabled) {
					// TODO (item repair) disable it when hovering over an item in a creative tab
					Slot hovered = invScreen.getSlotUnderMouse();
					if (hovered != null) {
						ItemStack item = hovered.getItem();
						if (!item.isEmpty()) {
							Container inventory = context.getUser() instanceof Player player ? player.getInventory() : null;
							UncraftHandler recipes = UncraftHandler.get(level);
							var fitting = recipes.getFittingFor(item, inventory);
							active = fitting != null && !fitting.isEmpty();
						}
					}
				}
				if (!active) {
					return ConditionCheck.NEGATIVE;
				}
			}
		}
		
		return super.checkSpecificConditions(context);
	}


	// TODO (item repair) CD heal particles on the model of the item being repaired
	// TODO (item repair) sounds
	public static class ItemUncraft extends EntityActionInstance {
		public Optional<ContainerSlotInput> inputInvSlot = Optional.empty();
		public ItemStack repairedStack = ItemStack.EMPTY;

		public ItemUncraft(EntityActionType ability) {
			super(ability);
		}

		@Override
		public void extraClientInput(FriendlyByteBuf input) {
			inputInvSlot = NetworkUtil.readOptional(input, ContainerSlotInput.STREAM_CODEC);
		}

		@Override
		public void onActionSet(@Nullable EntityActionInstance prevAction) {
			LivingEntity standUser = powerUser.getEntityLiving(level());
			if (inputInvSlot != null && inputInvSlot.isPresent() && standUser instanceof Player player) {
				repairedStack = inputInvSlot.get().getItem(player);
			}
		}

		@Override
		public void actionTick() {
			Level level = level();
			Container inventory = getPowerUser() instanceof Player player ? player.getInventory() : null;
			if (!level.isClientSide()) {
				if (repairedStack.isEmpty()) {
					setPhase(ActionPhase.RECOVERY, 0);
					syncPhaseChanges();
				}
				else if (performer instanceof StandEntity stand) {
					LivingEntity user = getPowerUser();
					int tick = curPhaseTick;
					boolean isEnchantedBook = repairedStack.has(DataComponents.STORED_ENCHANTMENTS);
					ItemRepairResult repairProgress = CrazyDRepairItemAbility.repairTick(user, stand, 
							repairedStack, tick, () -> true /* the item is about to get turned into original ingredients anyway */);
					if (isEnchantedBook || (!repairProgress.isRepairing && CrazyDRepairItemAbility.isItemTransformationTick(tick, stand))) {
						RandomSource random = level.random;
						UncraftHandler recipes = UncraftHandler.get(level);
						if (recipes != null) {
							UncraftInstance recipe = recipes.get(repairedStack, user, inventory, random);
							if (recipe != null) {
								recipe.doItemPermutations(random, user, inventory);
								
								StandPower userPower = stand.getUserPower();
								if (userPower != null) {
									userPower.addExp(0.02f);
								}
							}
						}
					}
				}
			}
		}

		@Override
		public void onButtonStopHold() {
			startRecovery();
		}

		@Override
		public boolean canBeCancelledInto(EntityActionType cancellingAbility) {
			return true;
		}

	}

}
