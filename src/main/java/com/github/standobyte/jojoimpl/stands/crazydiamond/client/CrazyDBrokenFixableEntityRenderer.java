package com.github.standobyte.jojoimpl.stands.crazydiamond.client;

import com.github.standobyte.jojo.client.ClientPowerCache;
import com.github.standobyte.jojo.client.ClientTickables;
import com.github.standobyte.jojo.client.ClientTickables.Tickable;
import com.github.standobyte.jojo.client.input.ClientsideAim;
import com.github.standobyte.jojo.client.itemrender.custommodel.CustomItemRenderer;
import com.github.standobyte.jojo.init.power.ModStands;
import com.github.standobyte.jojo.powersystem.PowerClass;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntityFixAbility;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.neoforged.neoforge.client.ClientHooks;

public class CrazyDBrokenFixableEntityRenderer extends EntityRenderer<CrazyDBrokenFixableEntity> {
	private final ItemRenderer itemRenderer;

	public CrazyDBrokenFixableEntityRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.itemRenderer = context.getItemRenderer();
		ClientTickables.add(RenderConditionCheck.instance);
	}

	@Override
	public ResourceLocation getTextureLocation(CrazyDBrokenFixableEntity entity) {
		return null;
	}

	@Override
	protected int getBlockLightLevel(CrazyDBrokenFixableEntity entity, BlockPos pos) {
		return 15;
	}
	
	@Override
	public void render(CrazyDBrokenFixableEntity entity, float entityYaw, float partialTicks, 
			PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
		if (!RenderConditionCheck.instance.render) return;
		
		ItemStack item = entity.getItem();
		BakedModel itemModel = itemRenderer.getModel(item, entity.level(), null, entity.getId());
		itemModel = ClientHooks.handleCameraTransforms(poseStack, itemModel, ItemDisplayContext.GROUND, false);
		
		poseStack.pushPose();
		switch (entity.getFixableType()) {
			case EYE_OF_ENDER -> {
				if (!entity.isBeingFixed()) {
					poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
					
					poseStack.translate(-0.5F, -0.5F, -0.5F);
					CustomItemRenderer.renderItemNormally(poseStack, item, ItemDisplayContext.GROUND, 
							buffer, packedLight, OverlayTexture.NO_OVERLAY, 0x80FFFFFF, itemModel);
					
				}
			}
			case GHAST_FIREBALL, DRAGON_FIREBALL -> {
				if (!entity.isBeingFixed()) {
					poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
					
					poseStack.scale(3, 3, 3);
					poseStack.translate(-0.5F, -0.5F, -0.5F);
					CustomItemRenderer.renderItemNormally(poseStack, item, ItemDisplayContext.GROUND, 
							buffer, packedLight, OverlayTexture.NO_OVERLAY, 0x80FFFFFF, itemModel);
					
				}
			}
			case FIREWORK_ROCKET -> {
				if (!entity.isBeingFixed()) {
					Vec2 rotations = CrazyDBrokenFixableEntityFixAbility.shootRotations(entity, 
							ClientsideAim.getCameraLivingEntity(Minecraft.getInstance()), partialTicks);
					poseStack.mulPose(Axis.YP.rotationDegrees(180 - rotations.y));
					poseStack.mulPose(Axis.XP.rotationDegrees(-90 - rotations.x));
					
					poseStack.translate(-0.5F, -0.5F, -0.5F);
					CustomItemRenderer.renderItemNormally(poseStack, item, ItemDisplayContext.GROUND, 
							buffer, packedLight, OverlayTexture.NO_OVERLAY, 0x80FFFFFF, itemModel);
					
				}
			}
		}
		poseStack.popPose();
		
		super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
	}
	
	
	public static class RenderConditionCheck implements Tickable {
		public static final RenderConditionCheck instance = new RenderConditionCheck();
		public boolean render;
		
		private RenderConditionCheck() {}
		
		@Override
		public boolean tick() {
			if (Minecraft.getInstance().level != null) {
				StandPower standPower = ClientPowerCache.getPower(PowerClass.STAND);
				render = standPower != null && standPower.hasPower()
						&& standPower.getPowerType() == ModStands.CRAZY_DIAMOND.get()
						&& standPower.getCurTypeData().isSkillUnlocked("fix_broken_entity");
			}
			else {
				render = false;
			}
			
			return true;
		}
	}

}
