package com.github.standobyte.jojo.util.objects_java;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.RandomSource;

public class RandomFeaturePicker<T> {
	public T defaultValue;
	public List<RandomFeaturePicker.Variant<T>> variants = new ArrayList<>();

	public RandomFeaturePicker(T defaultValue) {
		this.defaultValue = defaultValue;
	}

	public void addVariant(T value, float chance) {
		variants.add(new RandomFeaturePicker.Variant<>(value, chance));
	}

	public T pick(RandomSource random) {
		for (RandomFeaturePicker.Variant<T> variant : variants) {
			if (random.nextFloat() < variant.chance) {
				return variant.value;
			}
		}
		return defaultValue;
	}


	public static class Variant<T> {
		public T value;
		public float chance;

		public Variant(T value, float chance) {
			this.value = value;
			this.chance = chance;
		}

	}

}
