package com.github.standobyte.jojoimpl.stands.crazydiamond.client;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.github.standobyte.jojo.client.input.ClientsideAim;
import com.github.standobyte.jojo.client.ui.hud_power.PowerHudControlsElement;
import com.github.standobyte.jojo.client.ui.marker.MarkerRenderer;
import com.github.standobyte.jojo.client.ui.utils.BlitFloat;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntityFixAbility;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class CrazyDBrokenFixableEntityMarker extends MarkerRenderer {

	public CrazyDBrokenFixableEntityMarker(Minecraft mc) {
		super("heal", mc);
		renderThroughBlocks = false;
		useStandSkinColor = true;
	}

	public Collection<CrazyDBrokenFixableEntity> entitiesNearby = Collections.emptyList();
	public Collection<CrazyDBrokenFixableEntity> aimedAt = Collections.emptyList();
	
	@Override
	public void tick() {
		entitiesNearby = Collections.emptyList();
		
		Collection<CrazyDBrokenFixableEntity> aimedAt = Collections.emptyList();
		if (shouldRender()) {
			LivingEntity aimingEntity = ClientsideAim.getCameraLivingEntity(mc);
			if (aimingEntity != null) {
				entitiesNearby = CrazyDBrokenFixableEntityFixAbility.getEntitiesAround(aimingEntity);
				if (!entitiesNearby.isEmpty()) {
					aimedAt = CrazyDBrokenFixableEntityFixAbility.pickAimedAt(aimingEntity, entitiesNearby.stream()).toList();
				}
			}
		}
		this.aimedAt = aimedAt;
	}

	@Override
	protected boolean shouldRender() {
		return CrazyDBrokenFixableEntityRenderer.RenderConditionCheck.instance.render;
	}

	@Override
	protected void updatePositions(List<MarkerInstance> list, float partialTick) {
		for (CrazyDBrokenFixableEntity entity : entitiesNearby) {
			MarkerInstance marker = new MarkerInstance(
					entityMarkerPos(entity, partialTick), 
					aimedAt.contains(entity));
			marker.timer = 1f - Mth.clamp((entity.tickCount + partialTick) / entity.lifeTime, 0f, 1f);
			list.add(marker);
		}
	}
	
	@Override
	protected void renderIconOnBorder(PoseStack poseStack, MarkerInstance marker, float partialTick) {
		PowerHudControlsElement.renderRadialIndicator(poseStack, 12, -9, 0, marker.timer, BlitFloat.NO_TINT);
	}
	
}
