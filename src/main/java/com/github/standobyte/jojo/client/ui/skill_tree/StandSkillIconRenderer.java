package com.github.standobyte.jojo.client.ui.skill_tree;

import com.github.standobyte.jojo.client.standskin.StandSkin;
import com.github.standobyte.jojo.client.standskin.sprites.AbilityIconSprites;
import com.github.standobyte.jojo.client.ui.utils.BlitFloat;
import com.github.standobyte.jojo.powersystem.PowerData;
import com.github.standobyte.jojo.powersystem.ability.condition.ConditionCheck;
import com.github.standobyte.jojo.powersystem.standpower.StandUnlockableSkill;
import com.github.standobyte.jojo.powersystem.unlockableskill.UnlockableSkill;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public interface StandSkillIconRenderer {
	public static final StandSkillIconRenderer DEFAULT = new StandSkillIconRenderer() {};
	
	default void drawSkillIcon(UnlockableSkill skill, AbilityIconSprites abilityIconSprites, StandSkin standSkin, 
			GuiGraphics guiGraphics, int x, int y, boolean drawAsSilhouette) {
		TextureAtlasSprite icon = abilityIconSprites.getAbilityIcon(skill.skillName, standSkin);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		BlitFloat.blit(guiGraphics.pose(), Minecraft.getInstance(), icon, 
				x, y, 16, 16, 0, skillSpriteColor(drawAsSilhouette));
	}
	
	public static int skillSpriteColor(boolean drawAsSilhouette) {
		return drawAsSilhouette ? 0x40000000 : BlitFloat.NO_TINT;
	}
	
	
	static boolean drawnAsSilhouette(UnlockableSkill skill, PowerData levelingData, ConditionCheck canUnlock) {
		return drawnAsSilhouette(levelingData.isSkillUnlocked(skill.skillName), canUnlock);
	}
	
	static boolean drawnAsSilhouette(boolean isUnlocked, ConditionCheck canUnlock) {
		return !isUnlocked && !canUnlock.positive() && canUnlock != StandUnlockableSkill.NOT_ENOUGH_EXP;
	}
	
}
