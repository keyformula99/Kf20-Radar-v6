package com.kf20.radar.hud;

import com.kf20.radar.config.ModConfig;
import com.kf20.radar.core.PlayerStats;
import com.kf20.radar.core.RadarManager;
import com.kf20.radar.core.ThreatLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/** Custom HUD panel drawn during the TEXT overlay phase. */
public class HudRenderer {

    private final ModConfig cfg;
    private final RadarManager radar;

    public HudRenderer(ModConfig cfg, RadarManager radar) {
        this.cfg = cfg;
        this.radar = radar;
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) return;
        if (!cfg.enabled || !cfg.hudEnabled) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;

        List<PlayerStats> entries = radar.getHudEntries();
        if (entries.isEmpty()) return;

        FontRenderer fr = mc.fontRendererObj;
        List<String> lines = new ArrayList<String>();
        lines.add(EnumChatFormatting.GOLD + "KF20 Radar "
                + EnumChatFormatting.GRAY + "[" + radar.getContextLabel() + "]");
        for (PlayerStats ps : entries) {
            lines.add(hudLine(ps));
        }

        int contentW = 0;
        for (String line : lines) {
            contentW = Math.max(contentW, fr.getStringWidth(line));
        }
        int lineHeight = fr.FONT_HEIGHT + 2;
        int contentH = lines.size() * lineHeight;

        ScaledResolution sr = new ScaledResolution(mc);
        float scale = (float) cfg.hudScale;
        int panelW = (int) ((contentW + 10) * scale);
        int panelH = (int) ((contentH + 8) * scale);
        int x = Math.max(2, Math.min(cfg.hudX, sr.getScaledWidth() - panelW - 2));
        int y = Math.max(2, Math.min(cfg.hudY, sr.getScaledHeight() - panelH - 2));

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1.0F);

        Gui.drawRect(-5, -5, contentW + 10, contentH + 6, 0x90000000);
        int ly = 0;
        for (String line : lines) {
            fr.drawStringWithShadow(line, 0, ly, 0xFFFFFF);
            ly += lineHeight;
        }

        GlStateManager.popMatrix();
    }

    private String hudLine(PlayerStats ps) {
        if (!ps.verified) {
            return EnumChatFormatting.GRAY + ps.name + " | Unverified";
        }
        ThreatLevel level = ThreatLevel.of(ps.fkdr, cfg);
        return EnumChatFormatting.WHITE + ps.name
                + EnumChatFormatting.GRAY + " | "
                + level.color + "FKDR " + ps.fkdrText()
                + EnumChatFormatting.GRAY + " | "
                + level.color + level.label;
    }
}
