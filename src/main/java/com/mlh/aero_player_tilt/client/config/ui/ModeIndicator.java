package com.mlh.aero_player_tilt.client.config.ui;

import com.mlh.aero_player_tilt.SideManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class ModeIndicator {
    private static final int PADDING_RIGHT = 6;
    private static final int COLOR_CLIENT_SERVER = 0xFF57C15A;
    private static final int COLOR_NO_SERVER_MOD = 0xFFD9534F;

    private ModeIndicator() {}

    public static void render(GuiGraphics gfx, int screenWidth, int topY, int mouseX, int mouseY) {
        String key;
        int color;
        switch (SideManager.getSide()) {
            case CLIENT_SERVER -> {
                key = "aero_player_tilt.configuration.mode.clientServer";
                color = COLOR_CLIENT_SERVER;
            }
            case NO_SERVER_MOD -> {
                key = "aero_player_tilt.configuration.mode.noServerMod";
                color = COLOR_NO_SERVER_MOD;
            }
            default -> {
                return;
            }
        }

        Component label = Component.translatable(key);
        Component tooltip = Component.translatable(key + ".tooltip");

        Font font = Minecraft.getInstance().font;
        int textW = font.width(label);
        int x = screenWidth - PADDING_RIGHT - textW;

        gfx.drawString(font, label, x, topY, color);

        boolean hovered = mouseX >= x && mouseX <= x + textW
                && mouseY >= topY && mouseY <= topY + font.lineHeight;
        if (hovered) {
            gfx.renderTooltip(font, tooltip, mouseX, mouseY);
        }
    }
}
