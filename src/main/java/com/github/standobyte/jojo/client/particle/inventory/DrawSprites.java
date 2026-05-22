package com.github.standobyte.jojo.client.particle.inventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

// Based on the OptimizedDrawer class from Inventory Particles by LopyMine (CC BY-ND 4.0)
// https://github.com/LopyMine/Inventory-Particles/blob/6babbe9ed68f88bf147f4bd7f99084dfd9a95834/src/main/java/net/lopymine/ip/renderer/OptimizedDrawer.java
public class DrawSprites {

	public static void drawParticleSprite(GuiGraphics guiGraphics, TextureAtlasSprite sprite,
			float x, float y, float width, float height, int color) {
		Matrix4f pose = new Matrix4f(guiGraphics.pose().last().pose());
		ParticleRenderContext particle = new ParticleRenderContext(pose, sprite, x, y, width, height, color);
		PER_ATLAS_CONTEXTS.computeIfAbsent(sprite.atlasLocation(), __ -> new ArrayList<>()).add(particle);
	}

	@Nullable
	private static BufferBuilder PARTICLES_BUFFER = null;

	private static final Map<ResourceLocation, List<ParticleRenderContext>> PER_ATLAS_CONTEXTS = new HashMap<>();

	public static void endDrawing() {
		if (PER_ATLAS_CONTEXTS.isEmpty()) {
			return;
		}

		PER_ATLAS_CONTEXTS.forEach((atlas, particles) -> {
			if (particles.isEmpty()) {
				return;
			}

			prepareParticlesBuffer(atlas);
			for (ParticleRenderContext particle : particles) {
				particle.render();
			}
			endParticlesBuffer();
			particles.clear();
		});
	}

	private static void prepareParticlesBuffer(ResourceLocation atlasId) {
		if (PARTICLES_BUFFER != null) {
			endParticlesBuffer();
		}
		RenderSystem.enableDepthTest();
		RenderSystem.enableBlend();
		RenderSystem.setShaderTexture(0, atlasId);
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		PARTICLES_BUFFER = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
	}

	private static void endParticlesBuffer() {
		if (PARTICLES_BUFFER == null) {
			return;
		}
		BufferUploader.drawWithShader(PARTICLES_BUFFER.buildOrThrow());
		RenderSystem.disableBlend();
		RenderSystem.disableDepthTest();
		PARTICLES_BUFFER = null;
	}

	private record ParticleRenderContext(Matrix4f pose, TextureAtlasSprite sprite,
			float x, float y, float width, float height, int color) {

		public void render() {
			if (PARTICLES_BUFFER == null) {
				return;
			}
			float x2 = x + width;
			float y2 = y + height;
			float z = 0F;
			float u1 = sprite.getU0();
			float u2 = sprite.getU1();
			float v1 = sprite.getV0();
			float v2 = sprite.getV1();

			PARTICLES_BUFFER.addVertex(pose, x, y, z).setUv(u1, v1).setColor(color);
			PARTICLES_BUFFER.addVertex(pose, x, y2, z).setUv(u1, v2).setColor(color);
			PARTICLES_BUFFER.addVertex(pose, x2, y2, z).setUv(u2, v2).setColor(color);
			PARTICLES_BUFFER.addVertex(pose, x2, y, z).setUv(u2, v1).setColor(color);
		}

	}

}
