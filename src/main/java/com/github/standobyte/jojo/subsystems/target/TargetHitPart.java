package com.github.standobyte.jojo.subsystems.target;

import com.github.standobyte.jojo.subsystems.target.HitResultUtil.AABBClip;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public enum TargetHitPart {
	HEAD,
	TORSO_ARMS,
	LEGS;
	
	public static TargetHitPart getHitPart(Entity aimingEntity, LivingEntity targetEntity) {
		AABBClip clip = HitResultUtil.getClipPos(aimingEntity, targetEntity.getBoundingBox());
		Vec3 clipPoint = clip.clipPoint();
		double targetY;
		if (clipPoint != null) {
			targetY = clipPoint.y;
		}
		else {
			targetY = clip.clipEnd().y;
		}
		
		double height = targetEntity.getBbHeight();
		targetY -= targetEntity.getY();
		double ratio = targetY / height;
		
		if (ratio < 0.8) {
			if (ratio < 0.45) {
				return LEGS;
			}
			else {
				return TORSO_ARMS;
			}
		}
		else {
			return HEAD;
		}
	}
	
}
