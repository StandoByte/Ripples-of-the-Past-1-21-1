package com.github.standobyte.jojoimpl.stands.crazydiamond;

import com.github.standobyte.jojo.config.RotpConfig;
import com.github.standobyte.jojo.init.power.ModStandAbilities;
import com.github.standobyte.jojo.powersystem.Power;
import com.github.standobyte.jojo.powersystem.PowerClass;
import com.github.standobyte.jojo.powersystem.ability.Ability;
import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.AbilityType;
import com.github.standobyte.jojo.powersystem.ability.condition.AvailableAbilities;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityHeavyPunchAbility.StandEntityHeavyPunch;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class CrazyDAngeloRockPunchInput extends Ability {

	public CrazyDAngeloRockPunchInput(AbilityType<?> abilityType, AbilityId abilityId) {
		super(abilityType, abilityId);
		isSubAbility = true;
	}
	
	@Override
	public Ability replaceWithSubAbility(Power<?> context, AvailableAbilities abilities) {
		LivingEntity user = context.getUser();
		if (user == null || !RotpConfig.canStandBreakBlocks(user)) return null;
		
		StandPower standPower = PowerClass.STAND.cast(context);		if (standPower == null) return null;
		StandEntity stand = standPower.getSummonedStandEntity();	if (stand == null) return null;
		EntityActionInstance curAction = stand.getCurStandAction();	if (curAction == null) return null;

		/* XXX Note (applies to other punch modifiers as well): 
		 * if you mash the combo too quickly, the heavy punch is still buffered
		 * (and is therefore not curAction) so it doesn't trigger.
		 * This can probably wait given that the fix isn't trivial, 
		 * and probably not too many ROTP players do inputs that fast.
		 * Still worth looking into at some point.
		 */
		if (curAction instanceof StandEntityHeavyPunch punch 
				&& punch.finisherValue >= 1
				&& punch.getPunchModifiers().isEmpty()) {
			abilities.replaceOtherAbilityWith(standPower, "restore_terrain", this);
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
				CrazyDAngeloRockPunchEffect punchEffect = ModStandAbilities.EFFECT_CD_PUNCH_ANGELO_ROCK.get().create(level);
				standPower.userStandEffects.addEffect(punchEffect);
			}
		}
	}
}
