package com.github.standobyte.jojo.client.entityanim.molang;

import org.apache.commons.lang3.mutable.MutableFloat;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import team.unnamed.mocha.runtime.ExecutionContext;
import team.unnamed.mocha.runtime.value.NumberValue;
import team.unnamed.mocha.runtime.value.Value;

/*
 ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⣤⡤⠤⠿⠻⢫⣿⣶⣼⡑⣧⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣠⠞⠁⠀⠀⠀⠀⠀⠀⠀⠉⠉⠙⠈⠑⠲⠦⣀⡀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠙⢤⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢠⠾⠉⠉⠉⠉⠉⠑⠒⠒⠒⠒⠤⠤⠤⢄⣀⣀⣀⣇⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⡟⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⡏
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣇⠤⠤⢄⣤⣤⣤⣀⣀⣀⣤⣤⣀⡀⠀⠀⠀⠀⠀⢸⡇⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢸⡆⠀⠈⠉⠉⠉⠉⠛⠛⠛⠋⠉⠛⠛⠛⠛⠛⠛⢻⠇⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣼⠇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⡿⠁
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⡿⠓⠋⠉⠓⠒⠒⠲⠤⠤⠤⣤⣤⣀⣀⣀⣀⡀⡏⠀⢀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⣼⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠈⠉⠉⢻⠋⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠘⣧⣬⡤⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠐⢺⡷⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⢹⡗⠛⠛⠒⠲⠶⣒⣒⣥⣤⣤⣤⣤⠤⠤⠴⢒⡶⣿⡇⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠉⠉⠉⠉⠉⠉⠉⠉⠉⢉⡿⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠹⡄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢠⠞⠁⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠙⢦⡀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣴⠋⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠙⠢⢤⡀⡀⠀⠀⠀⠀⠀⠀⣀⡤⠟⠃⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⡟⡇⠀⢀⣠⣶⠞⠉⠉⠀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⡟⣀⢀⡀⠸⢿⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢠⡾⠾⠄⠁⠀⠟⣾⡇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⣤⣮⣁⣠⠠⢄⣤⠄⢿⣇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⣠⢾⠝⠀⣹⠟⠁⠈⢻⣏⡀⢸⡿⡄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⠀⢠⡇⡇⠀⣴⡆⣸⣿⠁⠸⣿⣽⡄⠀⠀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⡄⠀⣴⠀⠀⠙⢁⣿⠇⠀⠀⠘⣿⣵⡄⠀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⢀⣤⡦⣄⣼⢻⣿⢿⣧⣀⣴⡿⠇⣤⣄⠠⠀⣸⣷⡀⠀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⢸⡱⣿⣿⡿⣿⣿⣿⣿⣿⣿⣴⣶⣿⣿⣷⠀⠉⠘⣧⢀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⠈⣻⣸⡿⠆⠉⠉⠀⠛⠉⠉⠍⠛⠉⠋⠁⠀⠀⠀⠈⣷⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⠀⠀⢘⣟⣿⡇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠈⣇⢧⠀⠀⠀⠀⠀
⠀⠀⠀⠀⢀⣾⣾⠟⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢨⣮⣷⠀⠀⠀⠀
⠀⠀⠀⢀⢟⣿⣁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢠⣄⠀⠀⠀⠀⠀⠈⠹⣾⡆⠀⠀⠀
⠀⠀⢠⡞⠀⠹⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠸⣿⡀⠀⠀⠀⠀⠀⠀⣶⣹⡄⠀⠀
⠀⢠⡞⠀⠇⢀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢻⣷⡀⠀⠀⠀⠀⠀⠨⠾⣇⠀⠀
⠀⡾⢡⣿⣿⡎⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⣷⠀⠀⠀⠀⠀⠐⢰⣿⡆⠀
⣼⡃⡉⠛⠋⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠈⣿⡆⢀⠀⠀⠀⠀⠔⠚⡏⠀
⣿⢉⢁⠀⢀⡀⢀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢸⣿⡄⢀⠀⠀⠀⢀⣼⣧⠀
⣿⡼⠟⠢⢶⡷⢿⡖⠆⠀⠀⠀⠀⠀⠠⠠⠄⠀⠄⠀⠀⠀⠄⠻⣿⠀⠀⠀⠀⠀⢛⣿⠀
 */
public class MutableFloatValue implements team.unnamed.mocha.runtime.value.Function<MutableFloat> {
	private final MutableFloat obj;

	public MutableFloatValue(MutableFloat obj) {
		this.obj = obj;
	}

	@Override
	public Value evaluate(@NotNull ExecutionContext<MutableFloat> context, @NotNull Arguments arguments) {
		return NumberValue.of(obj.floatValue());
	}


	@Override
	public float getAsNumber() {
		return obj.floatValue();
	}

	@Override
	public boolean getAsBoolean() {
		return obj.floatValue() != 0;
	}

	@Override
	public boolean isString() {
		return false;
	}

	@Override
	public @NotNull String getAsString() {
		return Float.toString(obj.floatValue());
	}

}
