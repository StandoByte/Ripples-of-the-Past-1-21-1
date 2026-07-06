package com.github.standobyte.jojo.client.entityrender;

import com.github.standobyte.jojo.client.entityrender.parsemodel.generic.BlockbenchMeshDefinition;
import com.google.common.collect.Iterables;

import net.minecraft.client.model.geom.ModelPart;

public class _ModelPart$Cube {

	public static ModelPart.Cube fromPolygons(ModelPart.Polygon[] polygons) {
		float minX = Float.MAX_VALUE;
		float minY = Float.MAX_VALUE;
		float minZ = Float.MAX_VALUE;
		float maxX = -Float.MAX_VALUE;
		float maxY = -Float.MAX_VALUE;
		float maxZ = -Float.MAX_VALUE;
		for (ModelPart.Polygon polygon : polygons) {
			for (ModelPart.Vertex vertex : polygon.vertices) {
				minX = Math.min(minX, vertex.pos.x);
				minY = Math.min(minY, vertex.pos.y);
				minZ = Math.min(minZ, vertex.pos.z);
				maxX = Math.max(maxX, vertex.pos.x);
				maxY = Math.max(maxY, vertex.pos.y);
				maxZ = Math.max(maxZ, vertex.pos.z);
			}
		}
		ModelPart.Cube cube = new ModelPart.Cube(0, 0, 
				minX, minY, minZ, 
				maxX - minX, maxY - minY, maxZ - minZ, 
				0, 0, 0, false, 1, 1, BlockbenchMeshDefinition.NO_DIRECTIONAL_FACES);
		cube.polygons = polygons;
		return cube;
	}

	public static ModelPart.Cube fromPolygons(Iterable<ModelPart.Polygon> polygons) {
		return fromPolygons(Iterables.toArray(polygons, ModelPart.Polygon.class));
	}
}
