package com.kf20.radar.core;

import com.kf20.radar.api.PikaApiClient;
import com.kf20.radar.config.ModConfig;
import com.kf20.radar.util.ChatUtil;
import com.kf20.radar.util.ClipboardUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/**
 * Core engine: BedWars context detection, player scanning, threat alerts,
 * chat history capture and clipboard exports. All game-state mutations run
 * on the main thread; HTTP runs on the API client's worker thread.
 */
public class RadarManager {

    public enum Context { NONE, LOBBY, MATCH }

    private static final int SIDEBAR_SLOT = 1;

    private final ModConfig cfg;
    private final StatsCache cache = new StatsCache();
    private final PikaApiClient api;

    /** Results delivered from the HTTP thread; drained on the client thread. */
    private final ConcurrentLinkedQueue<PlayerStats> incoming = new ConcurrentLinkedQueue<PlayerStats>();

    /** Players tracked in the current BedWars session. */
    private final Map<String, PlayerStats> session = new ConcurrentHashMap<String, PlayerStats>();
    private final Set<String> announced = ConcurrentHashMap.newKeySet();
    private final Set<String> pendingReplies = ConcurrentHashMap.newKeySet();

    /** Recent chat lines for Copy Chat (plain text, no color codes). */
    private final ArrayDequeCompat chatHistory = new ArrayDequeCompat();

    private Context context = Context.NONE;
    private Context lastContext = Context.NONE;
    private int scanTicker = 0;

    public RadarManager(ModConfig cfg) {
        this.cfg = cfg;
        this.api = new PikaApiClient(cfg, new Consumer<PlayerStats>() {
            @Override
            public void accept(PlayerStats stats) {
                incoming.add(stats); // thread-safe hand-off to main thread
            }
        });
    }

    // ------------------------------------------------------------------ //
    // Events
    // ------------------------------------------------------------------ //

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        // 1) Apply API results on the main thread.
        PlayerStats stats;
        while ((stats = incoming.poll()) != null) {
            onResult(stats);
        }

        // 2) Detect BedWars context and reset per-session data on transitions.
        context = detectContext();
        if (context == Context.NONE && lastContext != Context.NONE) {
            resetSession();
        } else if (context != Context.NONE && lastContext == Context.NONE) {
            announced.clear();
        }
        lastContext = context;

        // 3) Scan roughly once per second while scanning is allowed.
        if (!cfg.enabled) return;
        if (++scanTicker < 20) return;
        scanTicker = 0;

        boolean allowed = (context == Context.LOBBY && cfg.scanLobbies)
                || (context == Context.MATCH && cfg.scanMatches);
        Minecraft mc = Minecraft.getMinecraft();
        if (!allowed || mc.theWorld == null || mc.getNetHandler() == null) return;

        for (String name : collectNames(mc)) {
            PlayerStats cached = cache.get(name, System.currentTimeMillis(), cfg);
            if (cached != null) {
                session.put(name.toLowerCase(Locale.ROOT), cached);
                continue;
            }
            api.lookup(name); // async; duplicate/in-flight requests are dropped
        }
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        if (!cfg.enabled) return;
        try {
            String text = event.message.getUnformattedText();
            if (text == null || text.trim().isEmpty()) return;
            chatHistory.addLast(text);
            chatHistory.trimTo(Math.max(10, cfg.copyChatLines * 2));
        } catch (Throwable ignored) {
            // never let chat capture break the game
        }
    }

    // ------------------------------------------------------------------ //
    // Detection
    // ------------------------------------------------------------------ //

    private Context detectContext() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.theWorld == null || mc.getNetHandler() == null) return Context.NONE;

            ServerData server = mc.getCurrentServerData();
            if (server == null) return Context.NONE; // single player / LAN

            Scoreboard scoreboard = mc.theWorld.getScoreboard();
            ScoreObjective objective = scoreboard.getObjectiveInDisplaySlot(SIDEBAR_SLOT);
            if (objective == null) return Context.NONE;

            String title = EnumChatFormatting.getTextWithoutFormattingCodes(objective.getDisplayName());
            if (title == null) return Context.NONE;
            String t = title.toLowerCase(Locale.ROOT);
            boolean bedwars = t.contains("bedwar") || t.contains("bed war");
            if (!bedwars) return Context.NONE;

            int players = mc.getNetHandler().getPlayerInfoMap().size();
            boolean lobby = t.contains("lobby") || players > 20; // Pika matches cap well below this
            return lobby ? Context.LOBBY : Context.MATCH;
        } catch (Throwable t) {
            return Context.NONE;
        }
    }

    private List<String> collectNames(Minecraft mc) {
        Set<String> names = new LinkedHashSet<String>();
        String self = mc.getSession().getUsername();

        if (cfg.scanTabList && mc.getNetHandler() != null) {
            for (NetworkPlayerInfo info : mc.getNetHandler().getPlayerInfoMap()) {
                addIfRealPlayer(names, info.getGameProfile().getName(), self);
            }
        }
        if (names.isEmpty()) { // fallback: rendered world players
            for (Object o : mc.theWorld.playerEntities) {
                if (o instanceof EntityPlayer) {
                    addIfRealPlayer(names, ((EntityPlayer) o).getGameProfile().getName(), self);
                }
            }
        }
        return new ArrayList<String>(names);
    }

    /** Heuristic NPC filter: vanilla-style names only, never our own name. */
    private void addIfRealPlayer(Set<String> out, String name, String self) {
        if (name == null) return;
        if (name.equalsIgnoreCase(self)) return;
        if (name.length() < 3 || name.length() > 16) return;
        if (!name.matches("[A-Za-z0-9_]+")) return; // drops most NPC/placeholder names
        out.add(name);
    }

    private void resetSession() {
        session.clear();
        announced.clear();
    }

    // ------------------------------------------------------------------ //
    // Result handling
    // ------------------------------------------------------------------ //

    private void onResult(PlayerStats ps) {
        cache.put(ps);
        String key = ps.name.toLowerCase(Locale.ROOT);
        session.put(key, ps);

        if (pendingReplies.remove(key)) { // /stats <player>
            printStats(ps);
            return;
        }
        if (!ps.verified || !cfg.alertInChat) return;

        ThreatLevel level = ThreatLevel.of(ps.fkdr, cfg);
        if (level.ordinal() >= ThreatLevel.MEDIUM.ordinal()
                && ps.fkdr >= cfg.alertThreshold
                && announced.add(key)) {
            String colored = ChatUtil.PREFIX
                    + EnumChatFormatting.AQUA + ps.name
                    + EnumChatFormatting.WHITE + " | FKDR: " + ps.fkdrText()
                    + " | " + level.color + level.label + " Threat";
            ChatUtil.send(colored); // local chat only - never sent to others
        }
    }

    private void printStats(PlayerStats ps) {
        if (ps.verified) {
            StringBuilder sb = new StringBuilder();
            sb.append(ChatUtil.PREFIX)
              .append(EnumChatFormatting.AQUA).append(ps.name)
              .append(EnumChatFormatting.WHITE).append(" | FKDR: ").append(ps.fkdrText())
              .append(EnumChatFormatting.GRAY).append(" | FK: ").append(ps.finalKills)
              .append(" / FD: ").append(ps.finalDeaths);
            if (ps.wins != null) sb.append(" | Wins: ").append(ps.wins);
            if (ps.bedsBroken != null) sb.append(" | Beds: ").append(ps.bedsBroken);
            ChatUtil.send(sb.toString());
        } else {
            ChatUtil.send(ChatUtil.PREFIX
                    + EnumChatFormatting.YELLOW + ps.name
                    + EnumChatFormatting.GRAY + " | Unverified (" + ps.unverifiedReason + ")"
                    + " - not treated as nicked.");
        }
    }

    // ------------------------------------------------------------------ //
    // Public helpers (GUI + commands)
    // ------------------------------------------------------------------ //

    public Context getContext() {
        return context;
    }

    public String getContextLabel() {
        switch (context) {
            case LOBBY: return "Lobby";
            case MATCH: return "Match";
            default: return "Idle";
        }
    }

    public List<PlayerStats> getHudEntries() {
        List<PlayerStats> verified = new ArrayList<PlayerStats>();
        List<PlayerStats> unverified = new ArrayList<PlayerStats>();
        for (PlayerStats ps : session.values()) {
            (ps.verified ? verified : unverified).add(ps);
        }
        Collections.sort(verified, new Comparator<PlayerStats>() {
            @Override
            public int compare(PlayerStats a, PlayerStats b) {
                return Double.compare(b.fkdr, a.fkdr);
            }
        });
        Collections.sort(unverified, new Comparator<PlayerStats>() {
            @Override
            public int compare(PlayerStats a, PlayerStats b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        List<PlayerStats> out = new ArrayList<PlayerStats>(verified);
        if (cfg.showUnverified) out.addAll(unverified);
        if (out.size() > cfg.hudMaxPlayers) {
            out = new ArrayList<PlayerStats>(out.subList(0, cfg.hudMaxPlayers));
        }
        return out;
    }

    public List<String> getTrackedNames() {
        Set<String> names = new LinkedHashSet<String>();
        for (PlayerStats ps : session.values()) names.add(ps.name);
        for (PlayerStats ps : cache.all()) names.add(ps.name);
        return new ArrayList<String>(names);
    }

    public void requestLive(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_]{1,16}")) {
            ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.RED + "Invalid player name.");
            return;
        }
        pendingReplies.add(name.toLowerCase(Locale.ROOT));
        if (!cfg.apiEnabled) {
            onResult(PlayerStats.unverified(name, "API disabled in settings"));
            return;
        }
        ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.GRAY + "Looking up " + name + "...");
        api.lookup(name);
    }

    public void printSummary() {
        if (session.isEmpty()) {
            ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.GRAY
                    + (context == Context.NONE
                        ? "Not in a BedWars lobby/match - nothing tracked yet."
                        : "Scanning... no API results yet (or API disabled)."));
            return;
        }
        ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.GOLD + "Tracked: "
                + EnumChatFormatting.WHITE + session.size()
                + EnumChatFormatting.GOLD + " | Context: " + EnumChatFormatting.WHITE + getContextLabel()
                + EnumChatFormatting.GOLD + " | Alert if FKDR >= "
                + EnumChatFormatting.WHITE + String.format(Locale.US, "%.2f", cfg.alertThreshold));
        List<PlayerStats> entries = getHudEntries();
        int shown = 0;
        for (PlayerStats ps : entries) {
            if (shown >= 15) {
                ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.GRAY + "... and more (see HUD).");
                break;
            }
            if (ps.verified) {
                ThreatLevel level = ThreatLevel.of(ps.fkdr, cfg);
                ChatUtil.send(ChatUtil.PREFIX
                        + EnumChatFormatting.AQUA + ps.name
                        + EnumChatFormatting.WHITE + " | FKDR: " + ps.fkdrText()
                        + EnumChatFormatting.GRAY + " | FK: " + ps.finalKills + " / FD: " + ps.finalDeaths
                        + " | " + level.color + level.label);
            } else {
                ChatUtil.send(ChatUtil.PREFIX
                        + EnumChatFormatting.GRAY + ps.name + " | Unverified");
            }
            shown++;
        }
    }

    public void copyChatToClipboard() {
        List<String> all = chatHistory.snapshot();
        if (all.isEmpty()) {
            ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.GRAY + "No chat captured yet.");
            return;
        }
        int n = Math.min(all.size(), Math.max(1, cfg.copyChatLines));
        List<String> last = all.subList(all.size() - n, all.size());
        String text = String.join("\n", last);
        if (ClipboardUtil.copy(text)) {
            ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.GREEN
                    + "Copied " + n + " chat lines to your clipboard (local only, nothing sent).");
        } else {
            ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.RED + "Clipboard unavailable.");
        }
    }

    public void copyAlertsToClipboard() {
        String text = buildAlertsText();
        int threats = 0;
        for (PlayerStats ps : session.values()) {
            if (ps.verified && ThreatLevel.of(ps.fkdr, cfg).ordinal() >= ThreatLevel.MEDIUM.ordinal()) threats++;
        }
        if (ClipboardUtil.copy(text)) {
            ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.GREEN
                    + "Copied threat report (" + threats + " alerts) to your clipboard (local only, nothing sent).");
        } else {
            ChatUtil.send(ChatUtil.PREFIX + EnumChatFormatting.RED + "Clipboard unavailable.");
        }
    }

    /** Teammate-friendly plain-text report in the exact requested format. */
    public String buildAlertsText() {
        StringBuilder sb = new StringBuilder();
        sb.append("[KF20 Radar] BedWars threat report\n");
        List<PlayerStats> verified = new ArrayList<PlayerStats>();
        List<String> unverified = new ArrayList<String>();
        for (PlayerStats ps : session.values()) {
            if (ps.verified) verified.add(ps); else unverified.add(ps.name);
        }
        Collections.sort(verified, new Comparator<PlayerStats>() {
            @Override
            public int compare(PlayerStats a, PlayerStats b) {
                return Double.compare(b.fkdr, a.fkdr);
            }
        });
        int alerts = 0;
        for (PlayerStats ps : verified) {
            ThreatLevel level = ThreatLevel.of(ps.fkdr, cfg);
            if (level == ThreatLevel.LOW) continue;
            sb.append("[KF20 Radar] ").append(ps.name)
              .append(" | FKDR: ").append(ps.fkdrText())
              .append(" | ").append(level.label).append(" Threat\n");
            alerts++;
        }
        if (alerts == 0) sb.append("[KF20 Radar] No Medium+ threats detected.\n");
        if (!unverified.isEmpty()) {
            sb.append("[KF20 Radar] Unverified (no public stats found - NOT automatically considered nicked): ")
              .append(String.join(", ", unverified)).append('\n');
        }
        return sb.toString();
    }

    public void clearCache() {
        cache.clear();
        session.clear();
        announced.clear();
    }

    /** Minimal wrapper so callers never touch java.util.ArrayDeque generics directly. */
    private static class ArrayDequeCompat {
        private final java.util.ArrayDeque<String> deque = new java.util.ArrayDeque<String>();

        void addLast(String s) {
            deque.addLast(s);
        }

        void trimTo(int max) {
            while (deque.size() > max) deque.removeFirst();
        }

        boolean isEmpty() {
            return deque.isEmpty();
        }

        List<String> snapshot() {
            return new ArrayList<String>(Arrays.asList(deque.toArray(new String[deque.size()])));
        }
    }
}
