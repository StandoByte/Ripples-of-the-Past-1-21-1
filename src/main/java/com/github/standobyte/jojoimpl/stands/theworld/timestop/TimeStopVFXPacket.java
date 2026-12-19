package com.github.standobyte.jojoimpl.stands.theworld.timestop;

import java.util.Optional;

import com.github.standobyte.jojo.PacketsRegister;
import com.github.standobyte.jojo.client.shader.ModShaders;
import com.github.standobyte.jojo.client.shader.core.ManualInitPostChain;
import com.github.standobyte.jojo.client.sound.ClientsideSoundsHelper;
import com.github.standobyte.jojo.client.standskin.StandSkin;
import com.github.standobyte.jojo.client.standskin.StandSkinsLoader;
import com.github.standobyte.jojo.client.util.functions.ClientUtil;
import com.github.standobyte.jojo.init.ModSoundEvents;
import com.github.standobyte.jojo.util.functions_network.StreamCodecs;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.client.TimeStopClientState;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.client.TimeStopShader;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TimeStopVFXPacket(ResourceLocation standId, Optional<ResourceLocation> selectedSkin, Optional<Vec3> pos, int userId, int duration, TimeStopVFXState state) implements CustomPacketPayload {
	private static CustomPacketPayload.Type<TimeStopVFXPacket> type;
	
	public enum TimeStopVFXState {
		STARTUP,
		ACTIVE,
		FADE_OUT
	}
	
	
	public static class Handler implements PacketsRegister.PacketCodecHandler<TimeStopVFXPacket> {
		
		public Handler(ResourceLocation packetId) { 
			type = new CustomPacketPayload.Type<>(packetId);
		}

		@Override
		public Type<TimeStopVFXPacket> type() {
			return type;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, TimeStopVFXPacket> reader() {
			return STREAM_CODEC;
		}
		
		
		public static final StreamCodec<RegistryFriendlyByteBuf, TimeStopVFXPacket> STREAM_CODEC = StreamCodec.composite(
				ResourceLocation.STREAM_CODEC, TimeStopVFXPacket::standId,
				ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional), TimeStopVFXPacket::selectedSkin,
				StreamCodecs.VEC_3D_APPROX.apply(ByteBufCodecs::optional), TimeStopVFXPacket::pos, 
				ByteBufCodecs.INT, TimeStopVFXPacket::userId, 
				ByteBufCodecs.VAR_INT, TimeStopVFXPacket::duration,
				NeoForgeStreamCodecs.enumCodec(TimeStopVFXState.class), TimeStopVFXPacket::state, 
				TimeStopVFXPacket::new);

		@Override
		public void handle(TimeStopVFXPacket payload, IPayloadContext context) {
			context.enqueueWork(() -> {
				TimeStopShader timeStopShader = ModShaders.getInstance().timeStop;
				StandSkin standSkin = StandSkinsLoader.getInstance().getSkinFromId(payload.standId, payload.selectedSkin());
				StandSkin baseSkin = StandSkinsLoader.getInstance().getSkinFromId(payload.standId, Optional.empty());
				StandSkin shaderSkin = baseSkin != null ? baseSkin : standSkin;
				if (standSkin != null) {
					ManualInitPostChain vfx = shaderSkin.getShaderPostChain(TimeStopShader.SHADER_PATH);
					switch (payload.state) {
						case STARTUP -> {
							if (vfx != null) {
								timeStopShader.set(vfx, payload.userId(), payload.pos().orElse(null), payload.duration(), true);
							}
							SoundEvent timeStopSound = ClientsideSoundsHelper.withStandSkin(
									ModSoundEvents.TIME_STOP.get(), payload.standId, Optional.of(standSkin.skinId));
							ClientsideSoundsHelper.playSimpleSoundInstance(timeStopSound, 1, 1, SoundSource.AMBIENT, null);
						}
						case ACTIVE -> {
							if (vfx != null) {
								timeStopShader.set(vfx, payload.userId(), payload.pos().orElse(null), payload.duration(), false);
							}
						}
						case FADE_OUT -> {
							timeStopShader.startFadeOut();
							SoundEvent timeResumeSound = ClientsideSoundsHelper.withStandSkin(
									ModSoundEvents.TIME_RESUME.get(), payload.standId, Optional.of(standSkin.skinId));
							ClientsideSoundsHelper.playSimpleSoundInstance(timeResumeSound, 1, 1, SoundSource.AMBIENT, null);
						}
					}
				}
				
				TimeStopClientState.partialTick = ClientUtil.partialTick();
			});
		}
		
	}
	
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return type;
	}
	
}
