package com.github.standobyte.jojo.adventure.npc.debug.screen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;

public class EntryWithLiterallyJustAButton extends ContainerObjectSelectionList.Entry<EntryWithLiterallyJustAButton> {
	public Button button;
	public final List<Button> allButtons = new ArrayList<>(1);
	
	public EntryWithLiterallyJustAButton(Button button) {
		this.button = button;
		this.allButtons.add(button);
	}

	@Override
	public void render(GuiGraphics guiGraphics, int index, 
			int top, int left, int width, int height, 
			int mouseX, int mouseY, boolean hovering, float partialTick) {
		int i = left - 2 - (button.getWidth() - width) / 2;
		int j = top - 2;
		this.button.setPosition(i, j);
		this.button.render(guiGraphics, mouseX, mouseY, partialTick);
	}
	
    @Override
    public List<? extends GuiEventListener> children() {
        return allButtons;
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
        return allButtons;
    }
	
}
