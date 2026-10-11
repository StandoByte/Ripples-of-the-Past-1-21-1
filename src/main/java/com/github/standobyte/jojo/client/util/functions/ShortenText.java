package com.github.standobyte.jojo.client.util.functions;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;

public class ShortenText {

	public static MutableComponent shortenedTranslatable(String translatableKey) {
		return Component.translatable(keyIfShortenedExists(translatableKey));
	}

	public static MutableComponent shortenedTranslatable(String translatableKey, Object... args) {
		return Component.translatable(keyIfShortenedExists(translatableKey), args);
	}

	public static Component shortenIfAble(Component translatable) {
		if (translatable.getContents() instanceof TranslatableContents contents) {
			String translatableKey = contents.getKey();
			return shortenedTranslatable(translatableKey, contents.getArgs());
		}
		return translatable;
	}
	
	public static String keyIfShortenedExists(String translatableKey) {
		String shortKey = translatableKey + ".shortened";
		return Language.getInstance().has(shortKey) ? shortKey : translatableKey;
	}
}
