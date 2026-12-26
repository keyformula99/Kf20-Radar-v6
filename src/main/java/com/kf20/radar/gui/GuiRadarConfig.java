package com.kf20.radar.gui;

import com.kf20.radar.KF20Radar;
import com.kf20.radar.config.ModConfig;
import com.kf20.radar.util.ChatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;

/**
 * Settings GUI: /bwconfig or Right Shift.
 * Page 1: General + HUD + threat thresholds. Page 2: API & advanced.
 * All changes persist to the config file (saved on close/toggle).
 */
@SideOnly(Side.CLIENT)
public class GuiRadarConfig extends GuiScreen {

    private static final int BTN_PAGE_GENERAL = 100;
    private static final int BTN_PAGE_API = 101;
    private static final int BTN_TOGGLE_ENABLED = 10;
    private static final int BTN_TOGGLE_LOBBIES = 11;
    private static final int BTN_TOGGLE_MATCHES = 12;
    private static final int BTN_TOGGLE_CHAT = 13;
    private static final int BTN_TOGGLE_HUD = 14;
    private static final int BTN_TOGGLE_UNVERIFIED = 15;
    private static final int BTN_TOGGLE_API = 20;
    private static final int BTN_COPY_CHAT = 200;
    private static final int BTN_COPY_ALERTS = 201;
    private static final int BTN_CLEAR_CACHE = 202;
    private static final int BTN_LOOKUP_ME = 210;
    private static final int BTN_DONE = 300;

    private int page = 0;
    private final List<Slider> sliders = new ArrayList<Slider>();
    private final List<GuiTextField> fields = new ArrayList<GuiTextField>();
    private GuiTextField urlField;
    private GuiTextField headerField;
    private GuiTextField keyField;

    private ModConfig cfg() {
        return KF20Radar.config;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        sliders.clear();
        fields.clear();
        urlField = headerField = keyField = null;

        int cx = this.width / 2;
        buttonList.add(new GuiButton(BTN_PAGE_GENERAL, cx - 155, 28, 150, 20,
                (page == 0 ? "* " : "") + "General & HUD"));
        buttonList.add(new GuiButton(BTN_PAGE_API, cx + 5, 28, 150, 20,
                (page == 1 ? "* " : "") + "API & Advanced"));

        if (page == 0) {
            int y = 58;
            buttonList.add(new GuiButton(BTN_TOGGLE_ENABLED, cx - 155, y, 150, 20, onOff("Mod", cfg().enabled)));
            sliders.add(new Slider(1, cx + 5, y, 150, "Alert FKDR", 0, 10, cfg().alertThreshold, false,
                    v -> cfg().alertThreshold = v));
            y += 26;
            buttonList.add(new GuiButton(BTN_TOGGLE_LOBBIES, cx - 155, y, 150, 20, onOff("Scan Lobbies", cfg().scanLobbies)));
            sliders.add(new Slider(2, cx + 5, y, 150, "Medium FKDR", 0, 10, cfg().mediumThreshold, false,
                    v -> cfg().mediumThreshold = v));
            y += 26;
            buttonList.add(new GuiButton(BTN_TOGGLE_MATCHES, cx - 155, y, 150, 20, onOff("Scan Matches", cfg().scanMatches)));
            sliders.add(new Slider(3, cx + 5, y, 150, "High FKDR", 0, 10, cfg().highThreshold, false,
                    v -> cfg().highThreshold = v));
            y += 26;
            buttonList.add(new GuiButton(BTN_TOGGLE_CHAT, cx - 155, y, 150, 20, onOff("Chat Alerts", cfg().alertInChat)));
            sliders.add(new Slider(4, cx + 5, y, 150, "Extreme FKDR", 0, 10, cfg().extremeThreshold, false,
                    v -> cfg().extremeThreshold = v));
            y += 26;
            buttonList.add(new GuiButton(BTN_TOGGLE_HUD, cx - 155, y, 150, 20, onOff("HUD", cfg().hudEnabled)));
            sliders.add(new Slider(5, cx + 5, y, 150, "HUD X", 0, 500, cfg().hudX, true,
                    v -> cfg().hudX = (int) Math.round(v)));
            y += 26;
            buttonList.add(new GuiButton(BTN_TOGGLE_UNVERIFIED, cx - 155, y, 150, 20, onOff("Show Unverified", cfg().showUnverified)));
            sliders.add(new Slider(6, cx + 5, y, 150, "HUD Y", 0, 300, cfg().hudY, true,
                    v -> cfg().hudY = (int) Math.round(v)));
            y += 26;
            sliders.add(new Slider(7, cx - 155, y, 150, "HUD Scale", 0.5, 2.0, cfg().hudScale, false,
                    v -> cfg().hudScale = v));
            sliders.add(new Slider(8, cx + 5, y, 150, "HUD Rows", 1, 16, cfg().hudMaxPlayers, true,
                    v -> cfg().hudMaxPlayers = (int) Math.round(v)));
        } else {
            urlField = new GuiTextField(0, fontRendererObj, cx - 155, 68, 310, 16);
            urlField.setMaxStringLength(180);
            urlField.setText(cfg().apiBaseUrl);

            headerField = new GuiTextField(1, fontRendererObj, cx - 155, 106, 310, 16);
            headerField.setMaxStringLength(60);
            headerField.setText(cfg().apiKeyHeader);

            keyField = new GuiTextField(2, fontRendererObj, cx - 155, 144, 310, 16);
            keyField.setMaxStringLength(120);
            keyField.setText(cfg().apiKey);

            fields.add(urlField);
            fields.add(headerField);
            fields.add(keyField);

            int y = 176;
            buttonList.add(new GuiButton(BTN_TOGGLE_API, cx - 155, y, 150, 20, onOff("API Requests", cfg().apiEnabled)));
            sliders.add(new Slider(11, cx + 5, y, 150, "Cache TTL (s)", 30, 3600, cfg().cacheTtlSeconds, true,
                    v -> cfg().cacheTtlSeconds = (int) Math.round(v)));
            y += 26;
            sliders.add(new Slider(12, cx - 155, y, 150, "Request Interval (ms)", 250, 2000, cfg().requestIntervalMs, true,
                    v -> cfg().requestIntervalMs = (int) Math.round(v)));
            sliders.add(new Slider(13, cx + 5, y, 150, "Copy Chat Lines", 10, 100, cfg().copyChatLines, true,
                    v -> cfg().copyChatLines = (int) Math.round(v)));
        }

        int by = this.height - 30;
        if (page == 0) {
            buttonList.add(new GuiButton(BTN_COPY_CHAT, cx - 205, by, 100, 20, "Copy Chat"));
            buttonList.add(new GuiButton(BTN_COPY_ALERTS, cx - 100, by, 100, 20, "Copy Alerts"));
            buttonList.add(new GuiButton(BTN_CLEAR_CACHE, cx + 5, by, 100, 20, "Clear Cache"));
            buttonList.add(new GuiButton(BTN_DONE, cx + 110, by, 100, 20, "Done"));
        } else {
            buttonList.add(new GuiButton(BTN_LOOKUP_ME, cx - 105, by, 100, 20, "Lookup Me"));
            buttonList.add(new GuiButton(BTN_DONE, cx + 5, by, 100, 20, "Done"));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "KF20 Radar - Settings", this.width / 2, 14, 0xFFFFC94A);

        if (page == 1) {
            int cx = this.width / 2;
            fontRendererObj.drawStringWithShadow("API base URL - {player} is replaced with the username", cx - 155, 58, 0xA8A8A8);
            fontRendererObj.drawStringWithShadow("API key header (optional - leave empty to send none)", cx - 155, 96, 0xA8A8A8);
            fontRendererObj.drawStringWithShadow("API key (optional - stored locally only, never bundled)", cx - 155, 134, 0xA8A8A8);
            fontRendererObj.drawStringWithShadow(EnumChatFormatting.GRAY
                    + "Community-documented endpoint (not official). May change or rate-limit.", cx - 155, 162, 0x8A8A8A);
        }

        super.drawScreen(mouseX, mouseY, partialTicks); // buttons
        for (Slider slider : sliders) {
            slider.drawButton(mc, mouseX, mouseY);
        }
        for (GuiTextField field : fields) {
            field.updateCursorCounter();
            field.drawTextBox();
        }

        if (page == 0) {
            drawCenteredString(fontRendererObj, "Right Shift reopens this GUI  |  /stats lists tracked players",
                    this.width / 2, this.height - 46, 0x7A7A7A);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        for (GuiTextField field : fields) {
            field.mouseClicked(mouseX, mouseY, mouseButton);
        }
        for (Slider slider : sliders) {
            if (slider.mouseDown(mouseX, mouseY)) return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        for (Slider slider : sliders) {
            slider.mouseDrag(mouseX);
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        for (Slider slider : sliders) {
            slider.mouseUp();
        }
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            persistAndClose();
            return;
        }
        boolean fieldFocused = false;
        for (GuiTextField field : fields) {
            if (field.isFocused()) {
                field.textboxKeyTyped(typedChar, keyCode);
                fieldFocused = true;
            }
        }
        if (!fieldFocused) {
            super.keyTyped(typedChar, keyCode);
        }
    }

    @Override
    public void onGuiClosed() {
        persistAndClose();
        super.onGuiClosed();
    }

    private void persistAndClose() {
        saveFields();
        cfg().save();
        mc.displayGuiScreen(null);
    }

    private void saveFields() {
        if (urlField != null) cfg().apiBaseUrl = urlField.getText().trim();
        if (headerField != null) cfg().apiKeyHeader = headerField.getText().trim();
        if (keyField != null) cfg().apiKey = keyField.getText().trim();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case BTN_PAGE_GENERAL:
            case BTN_PAGE_API:
                saveFields();
                page = (button.id == BTN_PAGE_API) ? 1 : 0;
                initGui();
                break;
            case BTN_TOGGLE_ENABLED:
                cfg().enabled = !cfg().enabled;
                button.displayString = onOff("Mod", cfg().enabled);
                cfg().save();
                break;
            case BTN_TOGGLE_LOBBIES:
                cfg().scanLobbies = !cfg().scanLobbies;
                button.displayString = onOff("Scan Lobbies", cfg().scanLobbies);
                cfg().save();
                break;
            case BTN_TOGGLE_MATCHES:
                cfg().scanMatches = !cfg().scanMatches;
                button.displayString = onOff("Scan Matches", cfg().scanMatches);
                cfg().save();
                break;
            case BTN_TOGGLE_CHAT:
                cfg().alertInChat = !cfg().alertInChat;
                button.displayString = onOff("Chat Alerts", cfg().alertInChat);
                cfg().save();
                break;
            case BTN_TOGGLE_HUD:
                cfg().hudEnabled = !cfg().hudEnabled;
                button.displayString = onOff("HUD", cfg().hudEnabled);
                cfg().save();
                break;
            case BTN_TOGGLE_UNVERIFIED:
                cfg().showUnverified = !cfg().showUnverified;
                button.displayString = onOff("Show Unverified", cfg().showUnverified);
                cfg().save();
                break;
            case BTN_TOGGLE_API:
                cfg().apiEnabled = !cfg().apiEnabled;
                button.displayString = onOff("API Requests", cfg().apiEnabled);
                cfg().save();
                break;
            case BTN_COPY_CHAT:
                KF20Radar.radar.copyChatToClipboard();
                break;
            case BTN_COPY_ALERTS:
                KF20Radar.radar.copyAlertsToClipboard();
                break;
            case BTN_CLEAR_CACHE:
                KF20Radar.radar.clearCache();
                ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.GREEN + "Cache cleared.");
                break;
            case BTN_LOOKUP_ME:
                KF20Radar.radar.requestLive(mc.getSession().getUsername());
                break;
            case BTN_DONE:
                persistAndClose();
                break;
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private String onOff(String label, boolean state) {
        return label + ": " + (state
                ? EnumChatFormatting.GREEN + "ON"
                : EnumChatFormatting.RED + "OFF");
    }

    /** Self-contained slider (no dependency on version-specific vanilla widgets). */
    private class Slider extends GuiButton {
        private final double min;
        private final double max;
        private final boolean integer;
        private final String label;
        private final DoubleConsumer onChange;
        private double value;
        private boolean dragging;

        Slider(int id, int x, int y, int width, String label,
               double min, double max, double value, boolean integer, DoubleConsumer onChange) {
            super(id, x, y, width, 20, label);
            this.min = min;
            this.max = max;
            this.value = value;
            this.integer = integer;
            this.label = label;
            this.onChange = onChange;
            refreshLabel();
        }

        boolean mouseDown(int mouseX, int mouseY) {
            dragging = enabled && visible
                    && mouseX >= xPosition && mouseY >= yPosition
                    && mouseX < xPosition + width && mouseY < yPosition + height;
            if (dragging) updateFromMouse(mouseX);
            return dragging;
        }

        void mouseDrag(int mouseX) {
            if (dragging) updateFromMouse(mouseX);
        }

        void mouseUp() {
            dragging = false;
        }

        private void updateFromMouse(int mouseX) {
            double fraction = (mouseX - (xPosition + 4)) / (double) (width - 8);
            fraction = Math.max(0.0, Math.min(1.0, fraction));
            double v = min + fraction * (max - min);
            v = integer ? Math.round(v) : Math.round(v * 100.0) / 100.0;
            if (v != value) {
                value = v;
                refreshLabel();
                onChange.accept(value);
            }
        }

        private void refreshLabel() {
            displayString = label + ": "
                    + (integer ? String.valueOf((int) value)
                               : String.format(Locale.US, "%.2f", value));
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            boolean hovered = mouseX >= xPosition && mouseY >= yPosition
                    && mouseX < xPosition + width && mouseY < yPosition + height;
            drawRect(xPosition, yPosition, xPosition + width, yPosition + height, 0xFF2B2B2B);
            double fraction = (value - min) / (max - min);
            drawRect(xPosition + 2, yPosition + 2,
                    xPosition + 2 + (int) ((width - 4) * fraction),
                    yPosition + height - 2, 0xFF2E7CC4);
            drawCenteredString(mc.fontRendererObj, displayString,
                    xPosition + width / 2, yPosition + (height - 8) / 2,
                    hovered ? 0xFFFFC94A : 0xE0E0E0);
        }
    }
}
