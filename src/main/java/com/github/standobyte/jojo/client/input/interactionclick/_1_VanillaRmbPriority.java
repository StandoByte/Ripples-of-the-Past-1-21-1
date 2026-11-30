package com.github.standobyte.jojo.client.input.interactionclick;

import com.github.standobyte.jojo.client.input.ClientSideClickCopypasta;
import com.github.standobyte.jojo.client.input.controlscheme.ClientKey;
import com.github.standobyte.jojo.client.util.functions.ClientUtil;
import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.subsystems.entity_puppetcontrol.client.ClientEntityController;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public class _1_VanillaRmbPriority {

	public static boolean forceUseVanillaRMBIfApplicable(Minecraft mc, ClientKey pressedKey) {
		if (ClientKey.fromVanillaKeybind(mc.options.keyUse) == pressedKey
				&& JojoMod.config.getClient().rmbVanillaPriority.getAsBoolean()
				&& mc.options.keyUse.isConflictContextAndModifierActive()
				&& !mc.options.keyUse.isUnbound()) {
			LivingEntity useAsEntity = null;
			if (ClientUtil.getCameraEntity() == mc.player) {
				useAsEntity = mc.player;
			}
			else {
				ClientEntityController controller = ClientEntityController.getInstance();
				if (controller != null && controller.entityAsLiving != null) {
					useAsEntity = controller.entityAsLiving;
				}
			}
			
			if (useAsEntity != null) {
				InteractionResult result = ClientSideClickCopypasta.startUseItem();
				if (result != InteractionResult.PASS || useAsEntity.isUsingItem()) {
					mc.options.keyUse.setDown(true);
					return true;
				}
			}
		}
		
		return false;
	}
}
