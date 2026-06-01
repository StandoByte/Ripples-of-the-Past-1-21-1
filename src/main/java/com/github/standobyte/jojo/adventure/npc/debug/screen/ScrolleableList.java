package com.github.standobyte.jojo.adventure.npc.debug.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;

public class ScrolleableList extends ContainerObjectSelectionList<EntryWithLiterallyJustAButton> {

	public ScrolleableList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
		super(minecraft, width, height, y, itemHeight);
	}

	@Override
    public int getRowWidth() {
    	return this.width - 10;
    }

	// what's the point of making it protected...
	@Override
    public int addEntry(EntryWithLiterallyJustAButton entry) {
    	return super.addEntry(entry);
    }
	
}
