package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.Optional;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.client.input.AbilityInputState;
import com.github.standobyte.jojo.client.input.InputHandler;
import com.github.standobyte.jojo.core.JojoMod;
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
import com.github.standobyte.jojo.util.functions.ItemUtil;
import com.github.standobyte.jojo.util.functions_network.NetworkUtil;
import com.github.standobyte.jojo.util.objects_mc.ContainerSlotInput;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDRepairItemAbility.ItemRepairResult;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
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
							UncraftRecipes recipes = UncraftRecipes.get(level);
							active = recipes.exists(item);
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
			if (inputInvSlot != null && inputInvSlot.isPresent() && powerUser.getEntity(level()) instanceof Player player) {
				repairedStack = inputInvSlot.get().getItem(player);
			}
		}

		@Override
		public void actionTick() {
			Level level = level();
			if (!level.isClientSide()) {
				if (repairedStack.isEmpty()) {
					setPhase(ActionPhase.RECOVERY, 0);
					syncPhaseChanges();
				}
				else if (performer instanceof StandEntity stand) {
					LivingEntity user = getPowerUser();
					int tick = curPhaseTick;
					boolean isEnchantedBook = repairedStack.has(DataComponents.STORED_ENCHANTMENTS);
					ItemRepairResult repairProgress = CrazyDRepairItemAbility.repairTick(user, stand, repairedStack, tick);
					if (isEnchantedBook || (!repairProgress.isRepairing && CrazyDRepairItemAbility.isItemTransformationTick(tick, stand))) {
						RandomSource random = level.random;
						UncraftRecipes recipes = UncraftRecipes.get(level);
						if (recipes != null) {
							UncraftRecipes.RecipeData recipe = recipes.get(repairedStack, performer.getRandom(), level);
							if (recipe != null) {
								boolean gaveIngredients = false;
								for (Ingredient ingredient : recipe.ingredients()) {
									ItemStack[] ingrItems = ingredient.getItems();
									if (ingrItems.length > 0) {
										ItemStack ingrItem = ingrItems[random.nextInt(ingrItems.length)].copy();
										if (!ingrItem.isEmpty()) {
											if (ingrItem.getItem() == Items.BARRIER) {
												JojoMod.LOGGER.debug("WEEWOO");
											}
											ItemUtil.giveItemTo(user, ingrItem, true);
											gaveIngredients = true;
										}
									}
								}
								if (gaveIngredients) {
									repairedStack.shrink(recipe.resultCount());
								}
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
