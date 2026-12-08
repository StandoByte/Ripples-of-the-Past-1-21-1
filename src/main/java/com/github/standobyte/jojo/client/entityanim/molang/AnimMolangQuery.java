package com.github.standobyte.jojo.client.entityanim.molang;

import org.apache.commons.lang3.mutable.MutableFloat;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.github.standobyte.jojo.powersystem.entityaction.ActionOBB;
import com.github.standobyte.jojo.powersystem.entityaction.LivingComponentAction;
import com.github.standobyte.v1_21_4_stuff.renderstate.LivingEntityRenderState;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import team.unnamed.mocha.runtime.value.ObjectProperty;
import team.unnamed.mocha.runtime.value.ObjectValue;
import team.unnamed.mocha.runtime.value.Value;

public class AnimMolangQuery implements ObjectValue {
	public static final String NAMESPACE = "query";
	public static AnimMolangQuery instance = new AnimMolangQuery();
	public static final ObjectProperty NIL = ObjectProperty.property(Value.nil(), true);
	
	protected AnimMolangQuery() {
		reset();
	}
	
	final MutableFloat head_x_rotation = new MutableFloat();
	final MutableFloat head_y_rotation = new MutableFloat();
	final MutableFloat extendablePartLength = new MutableFloat();
	
	final ObjectProperty property__head_x_rotation = ObjectProperty.property(new MutableFloatValue(head_x_rotation), false);
	final ObjectProperty property__head_y_rotation = ObjectProperty.property(new MutableFloatValue(head_y_rotation), false);
	final ObjectProperty property__extendablePartLength = ObjectProperty.property(new MutableFloatValue(extendablePartLength), false);
	
	public void fillContext(AnimMolangVariables variables) {
		head_x_rotation.setValue(variables.xRot);
		head_y_rotation.setValue(variables.yRot);
		extendablePartLength.setValue(variables.extendablePartLength);
	}
	
	public void reset() {
		head_x_rotation.setValue(0);
		head_y_rotation.setValue(0);
		extendablePartLength.setValue(0);
	}
	
	@Override
	public @Nullable ObjectProperty getProperty(@NotNull String name) {
		return switch (name) {
			case "head_x_rotation" -> property__head_x_rotation;
			case "head_y_rotation" -> property__head_y_rotation;
            case "extendablePartLength" -> property__extendablePartLength;
            default -> NIL;
		};
	}
	
	
	public static ObjectProperty makeProperty(MutableFloat valueHolder) {
		return ObjectProperty.property(new MutableFloatValue(valueHolder), false);
	}
	
	public static class AnimMolangVariables {
		public float xRot;
		public float yRot;
		public float extendablePartLength;
		
		public static AnimMolangVariables set(
				float xRot, 
				float yRot, 
				float extendablePartLength
				) {
			reusedState.xRot = xRot;
			reusedState.yRot = yRot;
			reusedState.extendablePartLength = extendablePartLength;
			return reusedState;
		}
		
		public static AnimMolangVariables reusedState = new AnimMolangVariables();
		protected AnimMolangVariables() {}
		
		public static AnimMolangVariables extract(LivingEntity entity, float partialTick) {
			AnimMolangVariables state = AnimMolangVariables.reusedState;
			
			float f = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
			float bodyRot = LivingEntityRenderState.solveBodyRot(entity, f, partialTick);
			state.yRot = Mth.wrapDegrees(f - bodyRot);
			state.xRot = LivingEntityRenderState.getXRot(entity, partialTick);

			state.extendablePartLength = 0;
			if (LivingComponentAction.getCurEntityAction(entity) instanceof ActionOBB obbToRender && obbToRender.extendableOBB() != null){
				state.extendablePartLength = obbToRender.extendableOBB().getAnimLength(partialTick);
	        }
	        return state;
		}
		
	}
	
}

