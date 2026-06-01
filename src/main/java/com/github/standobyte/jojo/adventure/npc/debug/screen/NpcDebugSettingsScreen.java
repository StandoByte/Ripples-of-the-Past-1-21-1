package com.github.standobyte.jojo.adventure.npc.debug.screen;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

import org.lwjgl.glfw.GLFW;

import com.github.standobyte.jojo.adventure.npc.NpcInventoryExchangeContainer;
import com.github.standobyte.jojo.adventure.npc.PowerUserMobEntity;
import com.github.standobyte.jojo.adventure.npc.debug.ClNpcDebugFlagTogglePacket;
import com.github.standobyte.jojo.adventure.npc.debug.NpcFlags;
import com.github.standobyte.jojo.mechanics.clothes.client.ui.PlayerClothesScreen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

public class NpcDebugSettingsScreen extends AbstractContainerScreen<NpcInventoryExchangeContainer> {
	public PowerUserMobEntity npc;

	protected ScrolleableList flagsList;
	protected EditBox nameTextBox;
	protected Button setNameButton;
	protected Button setSkinButton;

	protected NpcDebugScreenTab curTab;
	protected Map<NpcDebugScreenTab, Collection<AbstractWidget>> widgetsPerTab;

	public NpcDebugSettingsScreen(NpcInventoryExchangeContainer menu, Inventory playerInventory, Component name) {
		super(menu, playerInventory, menu.character.getDisplayName());
		this.npc = menu.character;
	}

	@Override
	public void init() {
		super.init();

        this.titleLabelX += 74;
        this.titleLabelY -= 21;
        this.inventoryLabelX += 74;
        this.inventoryLabelY += 13;
        
        NpcDebugScreenTab[] tabs = NpcDebugScreenTab.values();
        for (int i = 0; i < tabs.length; i++) {
        	NpcDebugScreenTab tab = tabs[i];
        	addRenderableWidget(new Button.Builder(
        			Component.literal(tab.name().toLowerCase()), 
        			b -> setTab(tab))
        			.bounds(this.width - 60, i * 20, 60, 20)
        			.build());
        }

		int WIDTH = 150;
        widgetsPerTab = new EnumMap<>(NpcDebugScreenTab.class);
        Collection<AbstractWidget> widgets;
        
        // TODO NPC debug UI
        /*
         * character flags (the last 4)
         * aggro targets
         *   text field for names
         *   list with deletion button
         *   toggles to aggro to players and NPCs
         */
        
        widgetsPerTab.put(NpcDebugScreenTab.CHARACTER, widgets = new ArrayList<>());
        
        nameTextBox = addRenderableWidget(
        		new EditBox(minecraft.font, WIDTH + 15, 2, 150, 20, CommonComponents.EMPTY));
		if (npc.hasCustomName()) {
			nameTextBox.setValue(npc.getDisplayName().getString());
		}
        
        setNameButton = addRenderableWidget(
        		Button.builder(Component.literal("name"), b -> {
        			String newName = nameTextBox.getValue();
        			PacketDistributor.sendToServer(ClNpcDebugFlagTogglePacket.name(npc.getId(), newName));
        		}).bounds(nameTextBox.getX(), nameTextBox.getBottom(), 40, 20).build());
        
        setSkinButton = addRenderableWidget(
        		Button.builder(Component.literal("skin"), b -> {
        			String newName = nameTextBox.getValue();
        			PacketDistributor.sendToServer(ClNpcDebugFlagTogglePacket.skin(npc.getId(), newName));
        		}).bounds(nameTextBox.getX() + 40, nameTextBox.getBottom(), 40, 20).build());
        
        widgets.add(nameTextBox);
        widgets.add(setNameButton);
        widgets.add(setSkinButton);
        
        
        widgetsPerTab.put(NpcDebugScreenTab.AI, widgets = new ArrayList<>());

        flagsList = new ScrolleableList(minecraft, WIDTH, 
        		minecraft.getWindow().getGuiScaledHeight(), 0, 25);
        NpcFlags[] flags = NpcFlags.values();
        for (int i = 0; i < flags.length; ++i) {
        	NpcFlags flag = flags[i];
        	SettingButton button = new SettingButton(this, 5, 5 + i * 25, WIDTH, 20);
        	button.setBooleanFlag(flag);
        	EntryWithLiterallyJustAButton entry = new EntryWithLiterallyJustAButton(button);
        	flagsList.addEntry(entry);
        }
        addRenderableWidget(flagsList);
        
        widgets.add(flagsList);
        

        if (curTab == null) {
        	setTab(NpcDebugScreenTab.CHARACTER);
        }
	}
	
	protected void setTab(NpcDebugScreenTab tab) {
		for (var widgets : widgetsPerTab.entrySet()) {
			boolean isSelectedTab = tab == widgets.getKey();
			for (var widget : widgets.getValue()) {
				widget.visible = isSelectedTab;
			}
		}
		// TODO replace the widgets
		this.curTab = tab;
	}
	
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    	if (npc == null || !npc.isAlive()) {
    		onClose();
    		return;
    	}
    	// WHAT'S THE POINT OF MAKING THEM FINAL
    	//this.playerInventoryTitle = minecraft.player.getDisplayName();
    	//this.title = npc.getDisplayName();
    	super.render(guiGraphics, mouseX, mouseY, partialTick);

    	setSkinButton.active = PowerUserMobEntity.isLegitPlayerName(nameTextBox.getValue());
    	
    	switch (curTab) {
    		case CHARACTER -> {}
    		case INVENTORY -> {
    			int charX = leftPos - 86;
    			int charY = topPos - 55;
    			int playerY = topPos + 45;
    			PlayerClothesScreen.renderEntityInInventoryFollowsMouse(guiGraphics, 
    					charX, charY, charX + 170, charY + 180, 30, 0.0625F, mouseX, mouseY, npc);
    			PlayerClothesScreen.renderEntityInInventoryFollowsMouse(guiGraphics, 
    					charX, playerY, charX + 170, playerY + 180, 30, 0.0625F, mouseX, mouseY, minecraft.player);
    		}
    		case AI -> {}
    	}

		this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

	@Override
	protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {}



	/* Overrides to make the inventory slots not work in other screen modes.
	 * 
	 * Could've instead made a separate screen for each tab like normal,
	 * but that means opening and closing the container when the inventory tab is opened/closed,
	 * this means I have to make a packet for that or smth... that's a drag
	 */
	
	@Override
	protected void renderSlot(GuiGraphics guiGraphics, Slot slot) {
		if (curTab == NpcDebugScreenTab.INVENTORY) {
			super.renderSlot(guiGraphics, slot);
		}
	}
	
	@Override
	protected void renderSlotHighlight(GuiGraphics guiGraphics, Slot slot, int mouseX, int mouseY, float partialTick) {
		if (curTab == NpcDebugScreenTab.INVENTORY) {
			super.renderSlotHighlight(guiGraphics, slot, mouseX, mouseY, partialTick);
		}
	}

	@Override
	public Slot findSlot(double mouseX, double mouseY) {
		if (curTab == NpcDebugScreenTab.INVENTORY) {
			return super.findSlot(mouseX, mouseY);
		}
		return null;
	}

	@Override
	public boolean isHovering(Slot slot, double mouseX, double mouseY) {
		if (curTab == NpcDebugScreenTab.INVENTORY) {
			return super.isHovering(slot, mouseX, mouseY);
		}
		return false;
	}

	@Override
	protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
		if (curTab == NpcDebugScreenTab.INVENTORY) {
			super.renderLabels(guiGraphics, mouseX, mouseY);
		}
	}
	
	
	
	/* prevent the behavior on key press (closing the screen on E) 
	 * when what I want is to type that E with Screen#charTyped) instead
	 */
	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (getFocused() instanceof EditBox textBox
				&& textBox.canConsumeInput() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
			textBox.keyPressed(keyCode, scanCode, modifiers);
			return true;
		}

		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	
}
