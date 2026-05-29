package com.github.standobyte.jojoimpl.stands.crazydiamond.brokenblocks;

import com.github.standobyte.jojo.util.functions_network.StreamCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowyDirtBlock;

public record CDMisplacedBlock(BlockPos misplacedPos, Block block) {
	public static final MapCodec<CDMisplacedBlock> MAP_CODEC = RecordCodecBuilder.mapCodec(
			instance -> instance.group(
					BlockPos.CODEC.fieldOf("pos").forGetter(data -> data.misplacedPos),
					BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(data -> data.block))
			.apply(instance, CDMisplacedBlock::new));
	public static final Codec<CDMisplacedBlock> CODEC = MAP_CODEC.codec();
	
	public static final StreamCodec<RegistryFriendlyByteBuf, CDMisplacedBlock> TO_CLIENT = StreamCodecs.unitWhateverInput(new CDMisplacedBlock(null, null));
	
	
	public static boolean isBasicallySameBlock(Block block1, Block block2) {
		return block1 == block2 || _blockCheck(block1, block2) || _blockCheck(block2, block1);
	}
	
	static boolean _blockCheck(Block block1, Block block2) {
		return block1 == Blocks.DIRT && block2 instanceof SnowyDirtBlock;
	}
	
}
