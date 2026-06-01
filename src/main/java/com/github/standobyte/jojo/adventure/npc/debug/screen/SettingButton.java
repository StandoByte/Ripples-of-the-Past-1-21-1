package com.github.standobyte.jojo.adventure.npc.debug.screen;

import com.github.standobyte.jojo.adventure.npc.debug.ClNpcDebugFlagTogglePacket;
import com.github.standobyte.jojo.adventure.npc.debug.NpcFlags;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class SettingButton extends Button {
	public NpcDebugSettingsScreen screen;
	public NpcFlags flag;

	public SettingButton(NpcDebugSettingsScreen screen, int x, int y, int width, int height) {
		super(x, y, width, height, CommonComponents.EMPTY, b -> {}, Button.DEFAULT_NARRATION);
		this.screen = screen;
	}
	
	public void setBooleanFlag(NpcFlags flag) {
		this.flag = flag;
		setMessage(Component.literal(flag.name().toLowerCase()));
	}

	@Override
	protected boolean isValidClickButton(int button) {
		return true;
	}

	@Override
	public void onClick(double mouseX, double mouseY, int button) {
		if (flag != null && screen != null && screen.npc != null) {
			boolean curValue = screen.npc.getFlag(flag);
			if (screen.getMinecraft().isPaused()) {
				screen.npc.setFlag(flag, !curValue);
			}
			PacketDistributor.sendToServer(ClNpcDebugFlagTogglePacket.flag(screen.npc.getId(), flag, !curValue));
		}
	}

	@Override
    public void renderString(GuiGraphics guiGraphics, Font font, int color) {
		if (flag != null && screen != null && screen.npc != null) {
			boolean value = screen.npc.getFlag(flag);
			color = value ? 0xFF00FF00 : 0xFFFF0000;
		}
		super.renderString(guiGraphics, font, color);
    }

}
