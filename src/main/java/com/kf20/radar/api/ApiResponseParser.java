package com.kf20.radar.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.kf20.radar.core.PlayerStats;

import java.util.Locale;
import java.util.Map;

/**
 * Defensive parser for the PikaNetwork stats JSON.
 *
 * The endpoint is community-maintained (not an officially documented API),
 * so the response shape may differ or change over time. Strategy:
 *   1. Locate a BedWars node: stats.bedwars / root.bedwars / recursive search
 *      for an object that contains final-kill AND final-death keys.
 *   2. Read stats with common key aliases (final_kills / finalKills / ...),
 *      also checking "lifetime"/"overall"/"total" sub-objects.
 *   3. If nothing matches, the profile is returned UNVERIFIED with a reason.
 *      The mod never invents statistics.
 */
public final class ApiResponseParser {

    private static final String[] FK_KEYS = {"final_kills", "finalKills", "final_kills_bedwars"};
    private static final String[] FD_KEYS = {"final_deaths", "finalDeaths", "final_deaths_bedwars"};
    private static final String[] WIN_KEYS = {"wins", "wins_bedwars"};
    private static final String[] BED_KEYS = {"beds_broken", "bedsBroken", "beds_broken_bedwars"};
    private static final String[] BW_NODES = {"bedwars", "bw", "bedwarsstats"};
    private static final String[] LIFETIME_NODES = {"lifetime", "overall", "total", "all"};

    private ApiResponseParser() {}

    public static PlayerStats parse(String name, String body) {
        try {
            JsonElement root = new com.google.gson.JsonParser().parse(body);
            if (root == null || !root.isJsonObject()) {
                return PlayerStats.unverified(name, "unexpected API response");
            }
            JsonObject bw = findBedwarsNode(root.getAsJsonObject());
            if (bw == null) {
                return PlayerStats.unverified(name, "no BedWars stats section found");
            }
            Integer fk = findInt(bw, FK_KEYS);
            Integer fd = findInt(bw, FD_KEYS);
            if (fk == null || fd == null) {
                return PlayerStats.unverified(name, "final kills/deaths not present in response");
            }
            Integer wins = findInt(bw, WIN_KEYS);
            Integer beds = findInt(bw, BED_KEYS);

            double fkdr = computeFkdr(fk, fd);
            return new PlayerStats(name, fk, fd, fkdr, wins, beds, System.currentTimeMillis());
        } catch (Exception e) {
            return PlayerStats.unverified(name, "API response could not be parsed");
        }
    }

    public static double computeFkdr(int finalKills, int finalDeaths) {
        if (finalDeaths <= 0) {
            return finalKills > 0 ? finalKills : 0.0; // perfect-defense convention
        }
        return Math.round((finalKills / (double) finalDeaths) * 100.0) / 100.0;
    }

    private static JsonObject findBedwarsNode(JsonObject root) {
        JsonObject stats = getCaseInsensitive(root, new String[] {"stats"});
        if (stats != null) {
            JsonObject bw = getCaseInsensitive(stats, BW_NODES);
            if (bw != null) return bw;
        }
        JsonObject bw = getCaseInsensitive(root, BW_NODES);
        if (bw != null) return bw;
        return searchForStatsObject(root, 0);
    }

    /** Depth-limited recursive search for any object holding FK + FD keys. */
    private static JsonObject searchForStatsObject(JsonElement element, int depth) {
        if (element == null || !element.isJsonObject() || depth > 4) return null;
        JsonObject obj = element.getAsJsonObject();
        if (findInt(obj, FK_KEYS) != null && findInt(obj, FD_KEYS) != null) {
            return obj;
        }
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            JsonObject found = searchForStatsObject(entry.getValue(), depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    private static Integer findInt(JsonObject obj, String[] keys) {
        Integer direct = readInt(obj, keys);
        if (direct != null) return direct;
        // common wrappers: lifetime/overall/total/all
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            JsonElement value = entry.getValue();
            if (value != null && value.isJsonObject()
                    && matchesAny(normalize(entry.getKey()), LIFETIME_NODES)) {
                Integer nested = readInt(value.getAsJsonObject(), keys);
                if (nested != null) return nested;
            }
        }
        return null;
    }

    private static Integer readInt(JsonObject obj, String[] keys) {
        for (String key : keys) {
            JsonElement el = getCaseInsensitiveValue(obj, key);
            if (el != null && el.isJsonPrimitive()) {
                try {
                    return (int) Math.round(el.getAsDouble());
                } catch (NumberFormatException ignored) {
                    // not numeric - keep looking
                }
            }
        }
        return null;
    }

    private static JsonObject getCaseInsensitive(JsonObject obj, String[] candidates) {
        for (String candidate : candidates) {
            JsonElement el = getCaseInsensitiveValue(obj, candidate);
            if (el != null && el.isJsonObject()) return el.getAsJsonObject();
        }
        return null;
    }

    private static JsonElement getCaseInsensitiveValue(JsonObject obj, String key) {
        String wanted = normalize(key);
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            if (normalize(entry.getKey()).equals(wanted)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static String normalize(String key) {
        return key == null ? "" : key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static boolean matchesAny(String normalized, String[] candidates) {
        for (String candidate : candidates) {
            if (normalized.equals(normalize(candidate))) return true;
        }
        return false;
    }
}
