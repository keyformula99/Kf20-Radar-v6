package com.kf20.radar.core;

import java.util.Locale;

/**
 * Immutable snapshot of one player's public BedWars stats - or a marker
 * that the profile could not be verified. Unverified never means "nicked":
 * it only means no public stats were available from the configured API.
 */
public final class PlayerStats {

    public final String name;
    public final boolean verified;
    public final String unverifiedReason; // null when verified
    public final int finalKills;
    public final int finalDeaths;
    public final double fkdr;
    public final Integer wins;       // nullable - only if the API provides it
    public final Integer bedsBroken; // nullable - only if the API provides it
    public final long fetchedAt;

    public PlayerStats(String name, int finalKills, int finalDeaths, double fkdr,
                       Integer wins, Integer bedsBroken, long fetchedAt) {
        this.name = name;
        this.verified = true;
        this.unverifiedReason = null;
        this.finalKills = finalKills;
        this.finalDeaths = finalDeaths;
        this.fkdr = fkdr;
        this.wins = wins;
        this.bedsBroken = bedsBroken;
        this.fetchedAt = fetchedAt;
    }

    private PlayerStats(String name, String reason) {
        this.name = name;
        this.verified = false;
        this.unverifiedReason = reason;
        this.finalKills = 0;
        this.finalDeaths = 0;
        this.fkdr = 0.0;
        this.wins = null;
        this.bedsBroken = null;
        this.fetchedAt = System.currentTimeMillis();
    }

    public static PlayerStats unverified(String name, String reason) {
        return new PlayerStats(name, reason);
    }

    public String fkdrText() {
        return String.format(Locale.US, "%.2f", fkdr);
    }
}
