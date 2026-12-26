package com.kf20.radar.core;

import com.kf20.radar.config.ModConfig;
import net.minecraft.util.EnumChatFormatting;

public enum ThreatLevel {
    LOW("Low", EnumChatFormatting.GREEN),
    MEDIUM("Medium", EnumChatFormatting.YELLOW),
    HIGH("High", EnumChatFormatting.GOLD),
    EXTREME("Extreme", EnumChatFormatting.RED);

    public final String label;
    public final EnumChatFormatting color;

    ThreatLevel(String label, EnumChatFormatting color) {
        this.label = label;
        this.color = color;
    }

    public static ThreatLevel of(double fkdr, ModConfig cfg) {
        if (fkdr >= cfg.extremeThreshold) return EXTREME;
        if (fkdr >= cfg.highThreshold) return HIGH;
        if (fkdr >= cfg.mediumThreshold) return MEDIUM;
        return LOW;
    }
}
