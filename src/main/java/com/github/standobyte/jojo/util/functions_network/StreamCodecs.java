package com.github.standobyte.jojo.util.functions_network;

import java.util.OptionalInt;

import com.github.standobyte.jojo.util.objects_java.OptionalFloat;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class StreamCodecs {

	public static final StreamCodec<ByteBuf, OptionalFloat> OPTIONAL_FLOAT = new StreamCodec<ByteBuf, OptionalFloat>() {
		@Override
		public OptionalFloat decode(ByteBuf buf) {
			return buf.readBoolean() ? OptionalFloat.of(buf.readFloat()) : OptionalFloat.empty();
		}

		@Override
		public void encode(ByteBuf buf, OptionalFloat value) {
			buf.writeBoolean(value.isPresent());
			if (value.isPresent()) {
				buf.writeFloat(value.getAsFloat());
			}
		}
	};
	
	public static final StreamCodec<ByteBuf, OptionalInt> OPTIONAL_INT = new StreamCodec<ByteBuf, OptionalInt>() {
		@Override
		public OptionalInt decode(ByteBuf buf) {
			return buf.readBoolean() ? OptionalInt.of(buf.readInt()) : OptionalInt.empty();
		}

		@Override
		public void encode(ByteBuf buf, OptionalInt value) {
			buf.writeBoolean(value.isPresent());
			if (value.isPresent()) {
				buf.writeInt(value.getAsInt());
			}
		}
	};

	public static final StreamCodec<ByteBuf, Vec3> VEC_3D_APPROX = new StreamCodec<ByteBuf, Vec3>() {
		@Override
		public Vec3 decode(ByteBuf buf) {
			return new Vec3(
					buf.readInt() / 8.0, 
					buf.readInt() / 8.0, 
					buf.readInt() / 8.0);
		}

		@Override
		public void encode(ByteBuf buf, Vec3 value) {
			buf.writeInt((int) (value.x * 8.0));
			buf.writeInt((int) (value.y * 8.0));
			buf.writeInt((int) (value.z * 8.0));
		}
	};

	/** Unlike {@link StreamCodec#unit(Object)}, doesn't crash if you try to encode a different value.
	 *  Use for when the client only needs to have a dummy object as a sign of it existing on the server, not necessarily its contents. */
	public static <B, V> StreamCodec<B, V> unitWhateverInput(final V outputValue) {
		return new StreamCodec<B, V>() {
			@Override
			public V decode(B buf) {
				return outputValue;
			}

			@Override
			public void encode(B buf, V doesntMatter) {}
		};
	}

	public static <B extends FriendlyByteBuf, V> StreamCodec<B, V[]> array(final StreamCodec<B, V> codec) {
		return new StreamCodec<B, V[]>() {
			@Override
			public V[] decode(B buf) {
				int length = buf.readVarInt();
				@SuppressWarnings("unchecked")
				V[] array = (V[]) new Object[length];
				for (int i = 0; i < length; ++i) {
					array[i] = codec.decode(buf);
				}
				return array;
			}

			@Override
			public void encode(B buf, V[] value) {
				buf.writeVarInt(value.length);
				for (V element : value) {
					codec.encode(buf, element);
				}
			}
		};
	}
	
	public static final StreamCodec<FriendlyByteBuf, BlockState> DEFAULT_BLOCK_BLOCKSTATE = new StreamCodec<FriendlyByteBuf, BlockState>() {
		@Override
		public BlockState decode(FriendlyByteBuf buf) {
			return Block.stateById(buf.readInt());
		}

		@Override
		public void encode(FriendlyByteBuf buf, BlockState value) {
			buf.writeInt(Block.getId(value));
		}
	};
	
}
