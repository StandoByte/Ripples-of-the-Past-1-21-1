package com.github.standobyte.jojoimpl.stands.crazydiamond.uncraft;

import java.util.List;

public class UncraftRecipe {
	public List<UncraftIngredient> ingredients;
	public int resultCount;
	
	public UncraftRecipe(List<UncraftIngredient> ingredients, int resultCount) {
		this.ingredients = ingredients;
		this.resultCount = resultCount;
	}
	
}
