package com.github.standobyte.jojo.util.objects_java;

/** Used for adding multiple particles over time */
public class TickDeltaCounter {
	protected float counter;

	public int add(float tickDelta, float multiplier) {
		counter += tickDelta * multiplier;
		int intValue = (int) counter;
		counter -= intValue;
		return intValue;
	}
}
