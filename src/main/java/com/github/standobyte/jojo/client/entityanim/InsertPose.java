package com.github.standobyte.jojo.client.entityanim;

import static com.github.standobyte.jojo.client.entityanim.RotpAnimDefinition.EXPECTED_CHANNELS_COUNT;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.joml.Vector3f;

import com.github.standobyte.jojo.client.entityanim.molang.animelement.AnimationChannelQuery;
import com.github.standobyte.jojo.client.entityanim.molang.animelement.IAnimationChannel;
import com.github.standobyte.jojo.client.entityanim.molang.animelement.KeyframeQuery;
import com.github.standobyte.jojo.client.entityanim.pose.AnimFramePose;
import com.github.standobyte.jojo.client.entityanim.pose.AnimFramePose.ModelPartFrame;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.util.Mth;

public enum InsertPose {
	IDLE,
	PREV_ACTION;
	
	public static void insertPose(Map<String, List<IAnimationChannel>> boneAnimations, AnimFramePose pose, float time) {
		for (var poseBoneEntry : pose.pose.entrySet()) {
			String boneName = poseBoneEntry.getKey();
			List<IAnimationChannel> existingChannels = boneAnimations.computeIfAbsent(boneName, __ -> new ArrayList<>(EXPECTED_CHANNELS_COUNT));
			ModelPartFrame bonePose = poseBoneEntry.getValue();
			_insertIntoChannel(existingChannels, AnimationChannel.Targets.POSITION, bonePose.positionOffset, time);
			_insertIntoChannel(existingChannels, AnimationChannel.Targets.ROTATION, bonePose.rotationOffset, time);
			_insertIntoChannel(existingChannels, AnimationChannel.Targets.SCALE, bonePose.scaleOffset, time);
		}
	}
	
	public static void _insertIntoChannel(List<IAnimationChannel> dest, 
			AnimationChannel.Target channelType, Vector3f channelPoseVec, float timestamp) {
		for (IAnimationChannel destChannel : dest) {
			if (destChannel.target() == channelType) {
				AnimationChannelQuery channel = (AnimationChannelQuery) destChannel;
				KeyframeQuery[] curKeyframes = channel.rotpKeyframes();
				
				int insertionIndex = timestamp == 0 ? 0 : Mth.binarySearch(0, curKeyframes.length, index -> timestamp <= curKeyframes[index].getKeyframe().timestamp());
				int existingKeyframe = insertionIndex < curKeyframes.length && curKeyframes[insertionIndex].getKeyframe().timestamp() == timestamp ? insertionIndex : -1;
				
				// replace the values of existing keyframe
				if (existingKeyframe >= 0) {
					KeyframeQuery keyframeAtTimestamp = curKeyframes[existingKeyframe];
					if (keyframeAtTimestamp.isNumericLiteral()) {
						Vector3f targetVec = curKeyframes[existingKeyframe].getKeyframe().target();
						targetVec.set(channelPoseVec);
						RotpAnimDefinition.toBlockbenchVec(channelType, targetVec);
					}
					// ignore molang keyframes
					else {
						return;
					}
				}
				// insert the keyframe into the array
				else {
					KeyframeQuery newKeyframe = makeKeyframe(channelType, channelPoseVec, timestamp);
					KeyframeQuery[] keyframes = new KeyframeQuery[curKeyframes.length + 1];
					int i = 0;
					for (; i < insertionIndex; i++) {
						keyframes[i] = curKeyframes[i];
					}
					keyframes[i++] = newKeyframe;
					for (; i < keyframes.length; i++) {
						keyframes[i] = curKeyframes[i - 1];
					}
					channel.setKeyframes(keyframes);
				}
				
				return;
			}
		}

		// if the channel doesn't exist, create it with the keyframe
		KeyframeQuery newKeyframe = makeKeyframe(channelType, channelPoseVec, timestamp);
		IAnimationChannel newChannel = new AnimationChannelQuery(channelType, newKeyframe);
		dest.add(newChannel);
	}
	
	protected static KeyframeQuery makeKeyframe(AnimationChannel.Target channelType, Vector3f channelPoseVec, float timestamp) {
		channelPoseVec = new Vector3f(channelPoseVec);
		RotpAnimDefinition.toBlockbenchVec(channelType, channelPoseVec);
		return KeyframeQuery.constant(channelPoseVec, timestamp, AnimationChannel.Interpolations.LINEAR);
	}
	
}
