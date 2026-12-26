package com.github.standobyte.jojo.mixin.stand.theworld.timestop.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojoimpl.stands.theworld.timestop.client.TimeStopFrozenFrame;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

@Mixin(GameRenderer.class)
public class GameRendererFrozenFrameMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void onRenderHead(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        if (!renderLevel || Minecraft.getInstance().screen != null) {
            return;
        }
        if (TimeStopFrozenFrame.shouldFreezeScreen() && TimeStopFrozenFrame.isFrameReady()) {
            TimeStopFrozenFrame.renderFrozenToMainTarget();
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void onRenderReturn(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        if (!renderLevel) {
            return;
        }
        if (TimeStopFrozenFrame.shouldFreezeScreen() && !TimeStopFrozenFrame.isFrameReady()) {
            TimeStopFrozenFrame.captureFromMainTarget();
        }
    }
}
