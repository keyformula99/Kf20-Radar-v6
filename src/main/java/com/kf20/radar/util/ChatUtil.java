package com.kf20.radar.util;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

public final class ChatUtil {

    public static final String PREFIX =
            EnumChatFormatting.GOLD + "[KF20 Radar] " + EnumChatFormatting.RESET;

    private ChatUtil() {}

    /** Prints a line to the local chat GUI only. Never sends anything to other players. */
    public static void send(String line) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.ingameGUI != null) {
            mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(line));
        }
    }
}
