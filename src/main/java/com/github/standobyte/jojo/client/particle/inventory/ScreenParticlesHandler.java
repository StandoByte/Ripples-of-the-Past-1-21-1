package com.github.standobyte.jojo.client.particle.inventory;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Optional;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.client.util.functions.ClientUtil;
import com.github.standobyte.jojo.init.ModParticles;
import com.github.standobyte.jojo.util.OOPMoment;
import com.github.standobyte.jojo.util.objects_mc.ContainerSlotInput;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;

public class ScreenParticlesHandler {
	public static ScreenParticlesHandler INSTANCE = new ScreenParticlesHandler();
	
	@Nullable protected Screen renderInScreen;
	protected Collection<TextureSheetParticle> particles = new ArrayDeque<>();
	
	public void tick(Minecraft mc) {
		var iter = particles.iterator();
		while (iter.hasNext()) {
			Particle particle = iter.next();
			particle.tick();
			if (!particle.isAlive()) {
				iter.remove();
			}
		}
	}
	
	public void addFromSlot(Optional<ContainerSlotInput> slotInAction) {
		if (slotInAction.isPresent()) {
			Minecraft mc = Minecraft.getInstance();

			if (mc.screen instanceof AbstractContainerScreen invScreen) {
				ContainerSlotInput slotInput = slotInAction.get();
				Slot slot = slotInput.getSlot(invScreen.getMenu());
				if (slot != null) {
					renderInScreen = mc.screen;
					
					float x = invScreen.getGuiLeft() + slot.x + OOPMoment.RANDOM.nextInt(16);
					float y = invScreen.getGuiTop() + slot.y + OOPMoment.RANDOM.nextInt(16);
					TextureSheetParticle repairParticle = (TextureSheetParticle) mc.particleEngine.createParticle(
							ModParticles.CD_RESTORATION.get(), x, y, 0, 0, 0, 0);
					particles.add(repairParticle);
				}
			}
		}
	}
	
	public void render(Screen screen, GuiGraphics guiGraphics, float tickDelta) {
		if (this.renderInScreen != null && screen != this.renderInScreen) {
			this.renderInScreen = null;
			particles.clear();
			return;
		}
		
		float partialTick = ClientUtil.partialTick(Minecraft.getInstance().getTimer(), true);
		for (TextureSheetParticle particle : particles) {
			drawParticle(particle, guiGraphics, partialTick);
		}
		
		DrawSprites.endDrawing();
	}
	
	
	public static void drawParticle(TextureSheetParticle particle, GuiGraphics guiGraphics, float partialTick) {
		PoseStack poseStack = guiGraphics.pose();
		poseStack.pushPose();
		
		float x = (float) Mth.lerp(partialTick, particle.xo, particle.x);
		float y = (float) Mth.lerp(partialTick, particle.yo, particle.y);
		float scale = particle.getQuadSize(partialTick);
		float roll = Mth.lerp(partialTick, particle.oRoll, particle.roll);
		int color = FastColor.ARGB32.colorFromFloat(particle.alpha, particle.rCol, particle.gCol, particle.bCol);
		
		poseStack.mulPose(Axis.ZP.rotation(roll));
		poseStack.translate(x, y, 300F);
		poseStack.scale(scale, scale, 1);

		TextureAtlasSprite sprite = particle.sprite;
		DrawSprites.drawParticleSprite(guiGraphics, sprite, -32, -32, 64, 64, color);
		
		poseStack.popPose();
	}
	
}
