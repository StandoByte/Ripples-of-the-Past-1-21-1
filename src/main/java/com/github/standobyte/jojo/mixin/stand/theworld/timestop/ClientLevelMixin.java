package com.github.standobyte.jojo.mixin.stand.theworld.timestop.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.client.TimeStopClientState;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {

	@Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
	private void onTickNonPassenger(Entity entity, CallbackInfo ci) {
		if (TimeStopClientState.isTimeStopped && !TimeStopClientState.canSeeInStoppedTime) {
			if (entity != Minecraft.getInstance().player) {
				entity.setOldPosAndRot();
				entity.xOld = entity.getX();
				entity.yOld = entity.getY();
				entity.zOld = entity.getZ();
				entity.yRotO = entity.getYRot();
				entity.xRotO = entity.getXRot();
				if (entity instanceof LivingEntity living) {
					living.yBodyRotO = living.yBodyRot;
					living.yHeadRotO = living.yHeadRot;
					living.attackAnim = 0.0F;
					living.oAttackAnim = 0.0F;
					living.walkAnimation.setSpeed(0.0F);
				}
				if (entity instanceof StandEntity stand) {
					stand.rotO.rememberAngles(stand);
				}
				ci.cancel();
			}
		}
	}
}
