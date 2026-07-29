package com.github.standobyte.jojoimpl.stands.crazydiamond.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.github.standobyte.jojo.client.entityrender.parsemodel.CustomModelCube;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDAngeloRockEntity;
import com.github.standobyte.v1_21_4_stuff.missingmethods._ModelPart$Polygon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class CrazyDAngeloRockModel extends EntityModel<CrazyDAngeloRockEntity> {
	public final ModelPart upperHalf;
	public final ModelPart lowerHalf;
	public final ModelPart shadow;
	private final Map<ModelPart, List<ModelPart.Cube>> allCubesByParts;
	private final List<ModelPart.Cube> allCubes;
	private float progress;
	private final Set<ModelPart.Cube> visibleCubes;
	public boolean renderShadow = true;

	public CrazyDAngeloRockModel(ModelPart root) {
		upperHalf = root.getChild("upperHalf");
		lowerHalf = root.getChild("lowerHalf");
		shadow = root.getChild("shadow");
		
		allCubesByParts = new IdentityHashMap<>();
		allCubes = new ArrayList<>(upperHalf.cubes.size() + lowerHalf.cubes.size());
		visibleCubes = new HashSet<>();
		processRockCubes(upperHalf);
		processRockCubes(lowerHalf);
		Random random = new Random();
		Collections.shuffle(allCubes, random);
	}

	private void processRockCubes(ModelPart modelPart) {
		var originalCubes = modelPart.cubes;
		modelPart.cubes = new ArrayList<>(modelPart.cubes.size()); // needs to specifically be a mutable list as well
		/* remap the UV from the 64x64 texture size 
		 * (the Blockbench project used 4x4 stitched stone block textures to see how the model looks(
		 * to 16x16, which is the actual block texture size in the game
		 */
		for (ModelPart.Cube cube : originalCubes) {
			ModelPart.Polygon[] quads = new ModelPart.Polygon[cube.polygons.length];
			for (int i = 0; i < quads.length; i++) {
				ModelPart.Polygon originalQuad = cube.polygons[i];
				ModelPart.Vertex[] vertices = new ModelPart.Vertex[originalQuad.vertices.length];
				for (int j = 0; j < vertices.length; j++) {
					ModelPart.Vertex originalVertex = originalQuad.vertices[j];
					vertices[j] = new ModelPart.Vertex(originalVertex.pos, originalVertex.u * 4, originalVertex.v * 4);
				}
				quads[i] = _ModelPart$Polygon.create(vertices, originalQuad.normal);
			}
			modelPart.cubes.add(CustomModelCube.fromPolygons(quads));
		}
		
		allCubesByParts.put(modelPart, new ArrayList<>(modelPart.cubes));
		allCubes.addAll(modelPart.cubes);
		for (ModelPart child : modelPart.children.values()) {
			processRockCubes(child);
		}
	}

	@Override
	public void setupAnim(CrazyDAngeloRockEntity pEntity, float pLimbSwing, float pLimbSwingAmount, float pAgeInTicks, float pNetHeadYaw, float pHeadPitch) {
		float yRot = pNetHeadYaw * Mth.DEG_TO_RAD;
		upperHalf.yRot = yRot;
		lowerHalf.yRot = yRot;
		if (shadow != null) {
			shadow.yRot = yRot;
		}
	}

	public void setCreationAnim(CrazyDAngeloRockEntity pEntity, float progress) {
		progress = Mth.clamp(progress, 0, 1);
		if (progress == 0 && this.progress == 0 || progress == 1 && this.progress == 1) return;
		this.progress = progress;
		if (progress == 0) return;

		if (progress == 1) {
			visibleCubes.addAll(allCubes);
		}
		else {
			visibleCubes.clear();
			int renderParts = 1 + (int) (progress * allCubes.size());
			allCubes.stream().limit(renderParts).forEach(visibleCubes::add);
		}
		for (Map.Entry<ModelPart, List<ModelPart.Cube>> modelPartEntry : this.allCubesByParts.entrySet()) {
			ModelPart modelPart = modelPartEntry.getKey();
			if (modelPart.visible) {
				List<ModelPart.Cube> allCubes = modelPartEntry.getValue();
				modelPart.cubes.clear();
				allCubes.stream().filter(visibleCubes::contains).forEach(modelPart.cubes::add);
			}
		}
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
		if (progress == 0) return;
		poseStack.pushPose();
		poseStack.translate(0, -0.6, 0);
		upperHalf.render(poseStack, buffer, packedLight, packedOverlay, color);
		lowerHalf.render(poseStack, buffer, packedLight, packedOverlay, color);
		if (renderShadow && shadow != null) {
			shadow.render(poseStack, buffer, packedLight, packedOverlay, color);
		}
		poseStack.popPose();
	}

}
