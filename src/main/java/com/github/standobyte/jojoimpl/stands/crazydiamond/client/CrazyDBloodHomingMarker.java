package com.github.standobyte.jojoimpl.stands.crazydiamond.client;

import java.util.List;

import com.github.standobyte.jojo.client.standskin.StandSkin;
import com.github.standobyte.jojo.client.ui.marker.MarkerRenderer;
import com.github.standobyte.jojo.client.ui.utils.GuiIcon;
import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.init.power.ModStandAbilities;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBlockBulletAbility;
import com.github.standobyte.jojoimpl.stands.crazydiamond.DriedBloodDropsEffect;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public class CrazyDBloodHomingMarker extends MarkerRenderer {
	protected GuiIcon[] dropsByCount = new GuiIcon[] {
			new GuiIcon(JojoMod.resLoc("textures/icons/blood_drops_1.png"), 16, 16),
			new GuiIcon(JojoMod.resLoc("textures/icons/blood_drops_2.png"), 16, 16),
			new GuiIcon(JojoMod.resLoc("textures/icons/blood_drops_3.png"), 16, 16)
	};

	public CrazyDBloodHomingMarker(Minecraft mc) {
		super(null, null, mc);
		renderThroughBlocks = false;
		useStandSkinColor = true;
	}

	@Override
	protected boolean shouldRender() {
		// TODO hide the marker when the ability is not selected/on shift
		return true;
//		PrototypeAbilityHud hud = PowerHud.abilityHUDInstance;
//		ActionsOverlayGui hud = ActionsOverlayGui.getInstance();
//		return hud.showExtraActionHud(ModStandsInit.CRAZY_DIAMOND_BLOCK_BULLET.get())
//				&& !mc.player.isShiftKeyDown();
	}

	@Override
	protected void updatePositions(List<MarkerInstance> list, float partialTick) {
		fillWithStandEffectTargets(list, partialTick, ModStandAbilities.EFFECT_CD_BLOOD_DROPS.get(), CrazyDBlockBulletAbility.PLAYER_TRACKING_RANGE, mc, true);
	}

	@Override
	protected void renderIcon(PoseStack poseStack, MarkerInstance marker, float partialTick, StandSkin standSkin) {
		DriedBloodDropsEffect effect = (DriedBloodDropsEffect) marker.standEffect.get();
		int usages = Mth.clamp(effect.getUsages() - 1, 0, dropsByCount.length);
		dropsByCount[usages].render(poseStack, 0, 0);
	}
}
