package com.github.standobyte.jojo.util.random_mc_helpers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.util.OOPMoment;
import com.github.standobyte.jojo.util.functions.StringUtil;
import com.github.standobyte.jojo.util.functions.UtilFunctions;
import com.github.standobyte.jojo.util.objects_java.RandomFeaturePicker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.WeightedPlacedFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo.BiomeInfo;

public class PickTreeVariantFromBiome {
	
	public static void debug(ServerLevel level) {
		BiomeSource biomeSource = level.getChunkSource().getGenerator().getBiomeSource();
		for (Holder<Biome> biome : biomeSource.possibleBiomes()) {
			pick(biome, OOPMoment.RANDOM);
		}
	}
	
	static Map<ResourceLocation, RandomFeaturePicker<TreeVariant>> cache = new HashMap<>();
	@Nullable
	public static TreeVariant pick(Holder<Biome> biomeHolder, RandomSource random) {
		ResourceLocation biomeId = UtilFunctions.getId(biomeHolder);
		if (biomeId == null) return null;
		
		RandomFeaturePicker<TreeVariant> picker = null;
		if (cache.containsKey(biomeId)) {
			picker = cache.get(biomeId);
		}
		else {
			Biome biome = biomeHolder.value();
			BiomeInfo biomeInfo = biome.modifiableBiomeInfo().get();
			BiomeGenerationSettings biomeGen = biomeInfo.generationSettings();
			for (HolderSet<PlacedFeature> featureHolderSet : biomeGen.features()) {
				for (PlacedFeature placedFeature : featureHolderSet.stream().map(Holder::value).toList()) {
					ConfiguredFeature<?, ?> confFeature = placedFeature.feature().value();
					FeatureConfiguration config = confFeature.config();
					
					if (config instanceof RandomFeatureConfiguration withVariations) {
						PlacedFeature baseFeature = withVariations.defaultFeature.value();
						ConfiguredFeature<?, ?> confBaseFeature = baseFeature.feature().value();
						if (confBaseFeature.config() instanceof TreeConfiguration baseTree) {
							TreeVariant baseTreeVariant = TreeVariant.fromFeatureConfig(baseTree);
							picker = new RandomFeaturePicker<>(baseTreeVariant);
							for (WeightedPlacedFeature variation : withVariations.features) {
								ConfiguredFeature<?, ?> confVariation = variation.feature.value().feature().value();
								if (confVariation.config() instanceof TreeConfiguration variationTree) {
									TreeVariant otherVariant = TreeVariant.fromFeatureConfig(variationTree);
									if (!otherVariant.baseName.equals(baseTreeVariant.baseName)) {
										picker.addVariant(otherVariant, variation.chance);
									}
								}
							}
						}
					}
					else if (config instanceof TreeConfiguration treeConfig) {
						TreeVariant treeVariant = TreeVariant.fromFeatureConfig(treeConfig);
						picker = new RandomFeaturePicker<>(treeVariant);
					}
				}
			}
			cache.put(biomeId, picker);
		}
		
		return picker != null ? picker.pick(random) : null;
	}
	
	public static class TreeVariant {
		public ResourceLocation baseName;
		
		public static TreeVariant fromFeatureConfig(TreeConfiguration tree) {
			BlockState trunkBlockState = tree.trunkProvider.getState(OOPMoment.RANDOM, BlockPos.ZERO);
			ResourceLocation trunkId = UtilFunctions.getId(trunkBlockState.getBlockHolder());
			return new TreeVariant(trunkId.withPath(path -> StringUtil.trimEnding(path, "_log")));
		}
		
		public TreeVariant(ResourceLocation baseName) {
			this.baseName = baseName;
		}
		
		public ItemStack pickForUncraft(List<ItemStack> variants) {
			for (ItemStack item : variants) {
				ResourceLocation itemId = UtilFunctions.getItemId(item);
				if (itemId.getNamespace().equals(this.baseName.getNamespace())
						&& itemId.getPath().startsWith(this.baseName.getPath())
						&& !itemId.getPath().endsWith("_wood")) {
					return item;
				}
			}
			return ItemStack.EMPTY;
		}
	}
	
}
