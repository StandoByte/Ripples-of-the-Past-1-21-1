package com.github.standobyte.jojoimpl.stands.crazydiamond;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.customobjects.DamageSourceModified;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.powersystem.entityaction.EntityActionInstance;
import com.github.standobyte.jojo.powersystem.standpower.effect.StandEffectInstance;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public class CrazyDLeaveObjectPunchEffect extends StandEffectInstance {

	public CrazyDLeaveObjectPunchEffect(EntityCustomEffectType<?> effectType) {
		super(effectType);
		isFromStandAction = true;
	}
	
	@Override
	protected void start() {}
	
	@Override
	public boolean punchTargetPre(EntityActionInstance action, ActionTarget target, DamageSource damageSource) {
		((DamageSourceModified) damageSource).jojo_ripples$setNonLethal();
		return false;
	}
	
	@Override
	public void punchTargetPost(EntityActionInstance action, ActionTarget target, float damageDealt) {
		if (target.getEntity() instanceof LivingEntity targetLiving) {
			setTargetEntity(targetLiving);
		}
		else {
			remove();
		}
	}

	@Override
	protected void tick() {
		if (!level.isClientSide()) {
			LivingEntity target = getTargetLiving();
			if (standAction == null || standAction.isOver() && target == null) {
				remove();
				return;
			}

			if (target != null) {
				JojoMod.LOGGER.debug("{}", target.getDisplayName().getString());
				remove();
			}
		}
	}

	@Override
	protected void stop() {}

}
