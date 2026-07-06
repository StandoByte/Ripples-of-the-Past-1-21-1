package com.github.standobyte.jojoimpl.stands.crazydiamond.client;

import com.github.standobyte.jojo.client.entityrender.entities.SimpleEntityRenderer;
import com.github.standobyte.jojo.client.standskin.TextureFromStandSkin;
import com.github.standobyte.jojo.client.ui.utils.BlitFloat;
import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDAngeloRockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

public class CrazyDAngeloRockRenderer extends SimpleEntityRenderer<CrazyDAngeloRockEntity, CrazyDAngeloRockModel> {
	public static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/stone.png");
	public static final ResourceLocation[] CRACKS_TEXTURE = new ResourceLocation[] {
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_0.png"),
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_1.png"),
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_2.png"),
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_3.png"),
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_4.png"),
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_5.png"),
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_6.png"),
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_7.png"),
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_8.png"),
			ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_9.png")
	};
	private final TextureFromStandSkin shadowTexture;

	public CrazyDAngeloRockRenderer(EntityRendererProvider.Context renderManager) {
		super(renderManager);
		shadowTexture = new TextureFromStandSkin(
				JojoMod.resLoc("textures/entity/angelo_rock_shadow.png"), true);
		shadowTexture.defaultSkinId = JojoMod.resLoc("crazy_diamond");
	}

	@Override
	protected void doRender(CrazyDAngeloRockEntity entity, CrazyDAngeloRockModel model, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
		if (model.shadow != null) model.shadow.visible = false;
		BlockState blockUpper = entity.getUpperBlock();
		BlockState blockLower = entity.getLowerBlock();
		if (blockUpper.equals(blockLower)) {
			model.upperHalf.visible = true;
			model.lowerHalf.visible = true;
			renderRockPart(entity, blockUpper, model, partialTick, poseStack, buffer, packedLight);
		}
		else {
			model.upperHalf.visible = true;
			model.lowerHalf.visible = false;
			renderRockPart(entity, blockUpper, model, partialTick, poseStack, buffer, packedLight);
			model.upperHalf.visible = false;
			model.lowerHalf.visible = true;
			renderRockPart(entity, blockLower, model, partialTick, poseStack, buffer, packedLight);
		}

		if (model.shadow != null && entity.getCreationAnimProgress(partialTick) >= 1) {
			model.shadow.visible = true;
			model.upperHalf.visible = false;
			model.lowerHalf.visible = false;
			ResourceLocation shadowTexture = this.shadowTexture.getTextureLocation(entity);
			VertexConsumer vertexBuilder = buffer.getBuffer(RenderType.entityTranslucent(shadowTexture));
			model.renderToBuffer(poseStack, vertexBuilder, packedLight, OverlayTexture.NO_OVERLAY, BlitFloat.NO_TINT);
		}
	}

	private void renderRockPart(CrazyDAngeloRockEntity entity, BlockState blockState, CrazyDAngeloRockModel model, 
			float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
		ResourceLocation texture = CrazyDBlockBulletRenderer.getBlockTexture(blockState);
		if (texture == null) texture = TEXTURE;
		VertexConsumer vertexBuilder = buffer.getBuffer(model.renderType(texture));
		model.setCreationAnim(entity, entity.getCreationAnimProgress(partialTick));
		model.renderShadow = true;
		model.renderToBuffer(poseStack, vertexBuilder, packedLight, OverlayTexture.NO_OVERLAY, BlitFloat.NO_TINT);
		
		float damageRatio = entity.getDamageRatio();
		if (damageRatio > 0) {
			int texIndex = Mth.clamp((int) (damageRatio * CRACKS_TEXTURE.length), 0, CRACKS_TEXTURE.length - 1);
			ResourceLocation cracksTex = CRACKS_TEXTURE[texIndex];
			VertexConsumer vertexBuilder2 = buffer.getBuffer(RenderType.crumbling(cracksTex));
			model.renderShadow = false;
			model.renderToBuffer(poseStack, vertexBuilder2, packedLight, OverlayTexture.NO_OVERLAY, BlitFloat.NO_TINT);
			model.renderShadow = true;
		}
	}
}
