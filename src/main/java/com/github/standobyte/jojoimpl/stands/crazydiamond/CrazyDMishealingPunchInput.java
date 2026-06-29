package com.github.standobyte.jojoimpl.stands.crazydiamond;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.init.ModEntityAttributes;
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
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityHeavyPunchAbility.StandEntityHeavyPunch;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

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
	
	
	// Stuff for the status effects
	
	public static MobEffect addMishealedArmsModifier(MobEffect effectBeingInitialized) {
		return effectBeingInitialized
				.addAttributeModifier(Attributes.ATTACK_DAMAGE, JojoMod.resLoc("effect.mishealed_arms"), 
						-0.4F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}
	
	public static MobEffect addMishealedLegsModifier(MobEffect effectBeingInitialized) {
		return effectBeingInitialized
				.addAttributeModifier(Attributes.MOVEMENT_SPEED, JojoMod.resLoc("effect.mishealed_legs"), 
						-0.4F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
				.addAttributeModifier(ModEntityAttributes.CAN_SPRINT, JojoMod.resLoc("effect.mishealed_legs"), 
						-1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}


//	@EventBusSubscriber(modid = JojoMod.MOD_ID)
//	public static class EventHandler {
//		
//	}

}
