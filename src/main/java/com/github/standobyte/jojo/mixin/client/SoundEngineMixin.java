package com.github.standobyte.jojo.mixin.client;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojo.client.sound.bgmloop.BgmEngine;
import com.github.standobyte.jojo.client.sound.bgmloop.BgmInstance;
import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.client.TimeStopClientState;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.level.TimeStopLevelTracker;
import com.mojang.blaze3d.audio.Channel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

@Mixin(SoundEngine.class)
public class SoundEngineMixin {
	@Shadow public boolean loaded;
	@Shadow @Final private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

	@Unique
	private final Set<SoundInstance> jojo$pausedByTimeStop = new HashSet<>();

	@Inject(method = "play", at = @At("HEAD"), cancellable = true)
	public void blockSoundsInTimeStop(SoundInstance sound, CallbackInfo ci) {
		if (!loaded) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && TimeStopLevelTracker.hasATimeStop(mc.level)) {
			if (!jojo$isAllowedInTimeStop(sound)) {
				ci.cancel();
			}
		}
	}

	@Inject(method = "tick", at = @At("HEAD"))
	public void updateTimeStopSoundPause(boolean isGamePaused, CallbackInfo ci) {
		if (!loaded) return;
		Minecraft mc = Minecraft.getInstance();
		boolean timeStopped = mc.level != null && TimeStopLevelTracker.hasATimeStop(mc.level);

		if (timeStopped) {
			for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> entry : instanceToChannel.entrySet()) {
				SoundInstance sound = entry.getKey();
				if (!jojo$isAllowedInTimeStop(sound) && jojo$pausedByTimeStop.add(sound)) {
					entry.getValue().execute(Channel::pause);
				}
			}
			jojo$pausedByTimeStop.retainAll(instanceToChannel.keySet());
		}
		else if (!jojo$pausedByTimeStop.isEmpty()) {
			if (!isGamePaused) {
				for (SoundInstance sound : jojo$pausedByTimeStop) {
					ChannelAccess.ChannelHandle handle = instanceToChannel.get(sound);
					if (handle != null) {
						handle.execute(Channel::unpause);
					}
				}
			}
			jojo$pausedByTimeStop.clear();
		}
	}

	@Unique
	private boolean jojo$isAllowedInTimeStop(SoundInstance sound) {
		ResourceLocation loc = sound.getLocation();
		if (TimeStopClientState.isTimeStopped && !TimeStopClientState.canSeeInStoppedTime) {
			if (JojoMod.MOD_ID.equals(loc.getNamespace())) {
				String path = loc.getPath();
				return path.contains("time_stop") || path.contains("time_resume") || path.contains("timestop");
			}
			return sound.getSource() == SoundSource.MUSIC || sound.getSource() == SoundSource.RECORDS;
		}
		if (JojoMod.MOD_ID.equals(loc.getNamespace())) {
			return true;
		}
		if (sound.getSource() == SoundSource.PLAYERS) {
			return true;
		}
		return sound.getSource() == SoundSource.MASTER && sound.getAttenuation() == SoundInstance.Attenuation.NONE;
	}

	@Inject(method = "pause", at = @At("TAIL"))
	public void pauseSeparateChannels(CallbackInfo ci) {
		if (loaded) {
			BgmEngine bgmSystem = BgmEngine.getInstance();
			if (bgmSystem != null) {
				bgmSystem.pause();
			}
		}
	}

	@Inject(method = "resume", at = @At("TAIL"))
	public void resumeSeparateChannels(CallbackInfo ci) {
		if (loaded) {
			BgmEngine bgmSystem = BgmEngine.getInstance();
			if (bgmSystem != null) {
				bgmSystem.unpause();
			}
		}
	}
	
	@Inject(method = "updateCategoryVolume", at = @At("TAIL"))
	public void onUpdateCategoryVolume(SoundSource category, float volume, CallbackInfo ci) {
		if (loaded) {
			BgmEngine bgmSystem = BgmEngine.getInstance();
			if (bgmSystem != null) {
				bgmSystem.updateCategoryVolume(category, volume);
			}
		}
	}
	
	@Inject(method = "stopAll", at = @At("TAIL"))
	public void stopSeparateChannels(CallbackInfo ci) {
		jojo$pausedByTimeStop.clear();
		if (loaded) {
			BgmEngine bgmSystem = BgmEngine.getInstance();
			if (bgmSystem != null) {
				bgmSystem.stopBgm();
			}
		}
	}
	
	@Inject(method = "stop(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/sounds/SoundSource;)V", at = @At("TAIL"))
	public void stopSeparateChannelsMatchingCategory(@Nullable ResourceLocation soundName, @Nullable SoundSource category, CallbackInfo ci) {
		if (loaded && category != null) {
			BgmEngine bgmSystem = BgmEngine.getInstance();
			if (bgmSystem != null) {
				BgmInstance bgm = BgmEngine.getCurTrackPlaying();
				if (bgm != null && bgm.category == category) {
					bgmSystem.stopBgm();
				}
			}
		}
	}
	
	@Inject(method = "destroy", at = @At("HEAD"))
	public void cleanupBeforeLibraryReloads(CallbackInfo ci) {
		jojo$pausedByTimeStop.clear();
		if (loaded) {
			BgmEngine bgm = BgmEngine.getInstance();
			if (bgm != null) {
				bgm.clear();
			}
		}
	}
}
