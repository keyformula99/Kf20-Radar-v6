package com.kf20.radar.config;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

/**
 * Persistent settings backed by a Forge Configuration file.
 * No API keys are hardcoded - the key fields default to empty and are
 * stored only in the local config file on the player's own machine.
 */
public class ModConfig {

    /** Community-documented public endpoint. {player} is replaced with the username. */
    public static final String DEFAULT_API_BASE = "https://api.pika-network.net/api/v1/publicAPI/players/{player}";

    private final File file;

    // general
    public boolean enabled = true;
    public boolean scanLobbies = true;
    public boolean scanMatches = true;
    public boolean scanTabList = true;
    public boolean alertInChat = true;
    public double alertThreshold = 1.0;   // "FKDR above 1.0" by default

    // hud
    public boolean hudEnabled = true;
    public boolean showUnverified = true;
    public int hudX = 6;
    public int hudY = 6;
    public double hudScale = 1.0;
    public int hudMaxPlayers = 8;

    // threat classification
    public double mediumThreshold = 1.0;
    public double highThreshold = 2.0;
    public double extremeThreshold = 5.0;

    // api
    public boolean apiEnabled = true;
    public String apiBaseUrl = DEFAULT_API_BASE;
    public String apiKeyHeader = ""; // optional, empty = no header sent
    public String apiKey = "";       // optional, empty = no key sent
    public int cacheTtlSeconds = 300;
    public int unverifiedTtlSeconds = 60;
    public int requestIntervalMs = 600;

    // utilities
    public int copyChatLines = 20;

    public ModConfig(File file) {
        this.file = file;
    }

    public void load() {
        Configuration c = new Configuration(file);
        c.load();

        enabled = c.get("general", "enabled", enabled, "Master switch for KF20 Radar.").getBoolean();
        scanLobbies = c.get("general", "scanLobbies", scanLobbies, "Scan players in BedWars lobbies.").getBoolean();
        scanMatches = c.get("general", "scanMatches", scanMatches, "Scan players in BedWars matches.").getBoolean();
        scanTabList = c.get("general", "scanTabList", scanTabList, "Use the tab list (all players in game) instead of only rendered players.").getBoolean();
        alertInChat = c.get("general", "alertInChat", alertInChat, "Show threat alerts in local chat.").getBoolean();
        alertThreshold = c.get("general", "alertThreshold", alertThreshold, "Alert in chat when FKDR >= this value.").getDouble();

        hudEnabled = c.get("hud", "hudEnabled", hudEnabled, "Draw the HUD panel.").getBoolean();
        showUnverified = c.get("hud", "showUnverified", showUnverified, "List unverified profiles on the HUD.").getBoolean();
        hudX = c.get("hud", "hudX", hudX, "HUD X position (scaled pixels).").getInt();
        hudY = c.get("hud", "hudY", hudY, "HUD Y position (scaled pixels).").getInt();
        hudScale = c.get("hud", "hudScale", hudScale, "HUD text scale.").getDouble();
        hudMaxPlayers = c.get("hud", "hudMaxPlayers", hudMaxPlayers, "Max rows shown on the HUD.").getInt();

        mediumThreshold = c.get("threats", "mediumThreshold", mediumThreshold, "FKDR >= this is Medium threat.").getDouble();
        highThreshold = c.get("threats", "highThreshold", highThreshold, "FKDR >= this is High threat.").getDouble();
        extremeThreshold = c.get("threats", "extremeThreshold", extremeThreshold, "FKDR >= this is Extreme threat.").getDouble();

        apiEnabled = c.get("api", "apiEnabled", apiEnabled, "Fetch public stats from the configured API.").getBoolean();
        apiBaseUrl = c.get("api", "apiBaseUrl", apiBaseUrl, "Stats API base URL. Use {player} as the username placeholder.").getString();
        apiKeyHeader = c.get("api", "apiKeyHeader", apiKeyHeader, "Optional HTTP header name for an API key. Leave empty to send none.").getString();
        apiKey = c.get("api", "apiKey", apiKey, "Optional API key value. Stored locally only.").getString();
        cacheTtlSeconds = c.get("api", "cacheTtlSeconds", cacheTtlSeconds, "How long verified stats stay cached.").getInt();
        unverifiedTtlSeconds = c.get("api", "unverifiedTtlSeconds", unverifiedTtlSeconds, "How long unverified results are not retried.").getInt();
        requestIntervalMs = c.get("api", "requestIntervalMs", requestIntervalMs, "Minimum delay between API requests (politeness/rate limit).").getInt();

        copyChatLines = c.get("utilities", "copyChatLines", copyChatLines, "How many recent chat lines Copy Chat copies.").getInt();

        if (c.hasChanged()) c.save();
    }

    public void save() {
        Configuration c = new Configuration(file);

        c.get("general", "enabled", enabled).set(enabled);
        c.get("general", "scanLobbies", scanLobbies).set(scanLobbies);
        c.get("general", "scanMatches", scanMatches).set(scanMatches);
        c.get("general", "scanTabList", scanTabList).set(scanTabList);
        c.get("general", "alertInChat", alertInChat).set(alertInChat);
        c.get("general", "alertThreshold", alertThreshold).set(alertThreshold);

        c.get("hud", "hudEnabled", hudEnabled).set(hudEnabled);
        c.get("hud", "showUnverified", showUnverified).set(showUnverified);
        c.get("hud", "hudX", hudX).set(hudX);
        c.get("hud", "hudY", hudY).set(hudY);
        c.get("hud", "hudScale", hudScale).set(hudScale);
        c.get("hud", "hudMaxPlayers", hudMaxPlayers).set(hudMaxPlayers);

        c.get("threats", "mediumThreshold", mediumThreshold).set(mediumThreshold);
        c.get("threats", "highThreshold", highThreshold).set(highThreshold);
        c.get("threats", "extremeThreshold", extremeThreshold).set(extremeThreshold);

        c.get("api", "apiEnabled", apiEnabled).set(apiEnabled);
        c.get("api", "apiBaseUrl", apiBaseUrl).set(apiBaseUrl);
        c.get("api", "apiKeyHeader", apiKeyHeader).set(apiKeyHeader);
        c.get("api", "apiKey", apiKey).set(apiKey);
        c.get("api", "cacheTtlSeconds", cacheTtlSeconds).set(cacheTtlSeconds);
        c.get("api", "unverifiedTtlSeconds", unverifiedTtlSeconds).set(unverifiedTtlSeconds);
        c.get("api", "requestIntervalMs", requestIntervalMs).set(requestIntervalMs);

        c.get("utilities", "copyChatLines", copyChatLines).set(copyChatLines);

        c.save();
    }
}
