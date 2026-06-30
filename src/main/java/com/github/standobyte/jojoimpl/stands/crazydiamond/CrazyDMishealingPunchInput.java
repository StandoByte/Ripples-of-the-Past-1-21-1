package com.github.standobyte.jojoimpl.stands.crazydiamond;

import java.util.ArrayDeque;
import java.util.Queue;

import com.github.standobyte.jojo.client.ClientProxy;
import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.init.ModEntityAttributes;
import com.github.standobyte.jojo.init.ModStatusEffects;
import com.github.standobyte.jojo.init.power.ModStandAbilities;
import com.github.standobyte.jojo.powersystem.Power;
import com.github.standobyte.jojo.powersystem.PowerClass;
import com.github.standobyte.jojo.powersystem.ability.Ability;
import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.AbilityType;
import com.github.standobyte.jojo.powersystem.ability.condition.AvailableAbilities;
import com.github.standobyte.jojo.powersystem.ability.condition.ConditionCheck;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojo.util.reflection.ClientReflection;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityHeavyPunchAbility.StandEntityHeavyPunch;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

public class CrazyDMishealingPunchInput extends Ability {

	public CrazyDMishealingPunchInput(AbilityType<?> abilityType, AbilityId abilityId) {
		super(abilityType, abilityId);
		isSubAbility = true;
	}
	
	@Override
	public ConditionCheck checkSpecificConditions(Power<?> context) {
		return ConditionCheck.GREEN_HIGHLIGHT;
	}
	
	@Override
	public Ability replaceWithSubAbility(Power<?> context, AvailableAbilities abilities) {
		StandPower standPower = PowerClass.STAND.cast(context);		if (standPower == null) return null;
		StandEntity stand = standPower.getSummonedStandEntity();	if (stand == null) return null;
		EntityActionInstance curAction = stand.getCurStandAction();	if (curAction == null) return null;

		if (curAction instanceof StandEntityHeavyPunch punch 
				&& punch.finisherValue >= 1
				&& punch.getPunchModifiers().isEmpty()) {
			abilities.replaceOtherAbilityWith(standPower, "heavy_punch", this);
		}
		
		return null;
	}
	
	@Override
	public void onClick(Level level, LivingEntity user, FriendlyByteBuf extraClientInput) {
		if (!level.isClientSide()) {
			StandPower standPower = StandPower.get(user);				if (standPower == null) return;
			StandEntity stand = standPower.getSummonedStandEntity();	if (stand == null) return;
			EntityActionInstance curAction = stand.getCurStandAction();	if (curAction == null) return;

			if (curAction instanceof StandEntityHeavyPunch punch
					&& punch.finisherValue >= 1
					&& punch.getPunchModifiers().isEmpty()) {
				CrazyDMishealingPunchEffect punchEffect = ModStandAbilities.EFFECT_CD_PUNCH_MISHEALING.get().create(level);
				standPower.userStandEffects.addEffect(punchEffect);
			}
		}
	}
	
	public static final int ARMS_ACTION_DELAY = 5;
	
	
	// Stuff for the status effects
	
	public static MobEffect addMishealedArmsModifier(MobEffect effectBeingInitialized) {
		return effectBeingInitialized
				.addAttributeModifier(Attributes.ATTACK_DAMAGE, JojoMod.resLoc("eff.cd_arms.dmg"), 
						-0.4F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
				.addAttributeModifier(Attributes.ATTACK_SPEED, JojoMod.resLoc("eff.cd_arms.spd"), 
						-0.75F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}
	
	public static MobEffect addMishealedLegsModifier(MobEffect effectBeingInitialized) {
		return effectBeingInitialized
				.addAttributeModifier(Attributes.MOVEMENT_SPEED, JojoMod.resLoc("eff.cd_legs.spd"), 
						-0.4f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
				.addAttributeModifier(ModEntityAttributes.CAN_SPRINT, JojoMod.resLoc("eff.cd_legs.run"), 
						-1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
				.addAttributeModifier(Attributes.JUMP_STRENGTH, JojoMod.resLoc("eff.cd_legs.jmp"), 
						-0.3f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
				.addAttributeModifier(Attributes.STEP_HEIGHT, JojoMod.resLoc("eff.cd_legs.st"), 
						-0.75f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}


	@EventBusSubscriber(modid = JojoMod.MOD_ID)
	public static class EventHandler {
	
		@SubscribeEvent
		public static void slowerItemUsage(LivingEntityUseItemEvent.Tick event) {
			LivingEntity entity = event.getEntity();
			if (entity.hasEffect(ModStatusEffects.MISHEALED_ARMS) && entity.tickCount % 2 == 0) {
				event.setDuration(event.getDuration() + 1);
			}
		}
	}

	@EventBusSubscriber(modid = JojoMod.MOD_ID, value = Dist.CLIENT)
	public static class ClientEventHandler {
		
		@SubscribeEvent
		public static void lowerMouseSensitivity(CalculatePlayerTurnEvent event) {
			LivingEntity entity = ClientProxy.getClientPlayer();
			if (entity.hasEffect(ModStatusEffects.MISHEALED_FACE)) {
				// -1/3 - full stop; the value is from -1/6 to 1/6 (0 on default settings)
				event.setMouseSensitivity(1.0 / 6 + (event.getMouseSensitivity() - 1) / 3);
			}
		}
		
		
		
		static Queue<ClickDelay> queue = new ArrayDeque<>();
		
		static class ClickDelay {
			int timer;
			int button;
			
			public ClickDelay(int timer, int button) {
				this.timer = timer;
				this.button = button;
			}
			
		}
	
		@SubscribeEvent
		public static void clientTick(ClientTickEvent.Pre event) {
			if (!queue.isEmpty()) {
				var iter = queue.iterator();
				while (iter.hasNext()) {
					ClickDelay timer = iter.next();
					if (--timer.timer <= 0) {
						isDelayedClick = true;
						switch (timer.button) {
							case 0 -> ClientReflection.startAttack();
							case 1 -> ClientReflection.startUseItem();
						}
						isDelayedClick = false;
						iter.remove();
					}
				}
			}
		}
		
		static boolean isDelayedClick = false;
		@SubscribeEvent
		public static void delayPlayerClick(InteractionKeyMappingTriggered event) {
			LivingEntity entity = ClientProxy.getClientPlayer();
			if (entity.hasEffect(ModStatusEffects.MISHEALED_ARMS)) {
				int mouseButton = event.isAttack() ? 0 : event.isUseItem() ? 1 : -1;
				if (mouseButton >= 0) {
					if (!isDelayedClick) {
						queue.add(new ClickDelay(ARMS_ACTION_DELAY, mouseButton));
						event.setCanceled(true);
					}
					else {
						event.setSwingHand(false);
					}
				}
			}
		}
	}

}
