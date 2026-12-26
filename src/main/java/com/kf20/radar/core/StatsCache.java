package com.kf20.radar.core;

import com.kf20.radar.config.ModConfig;

import java.util.Collection;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe stats cache with TTL. Verified entries live longer than
 * unverified ones so transient API failures are retried sooner.
 */
public class StatsCache {

    private final ConcurrentHashMap<String, PlayerStats> byName = new ConcurrentHashMap<String, PlayerStats>();

    public PlayerStats get(String name, long now, ModConfig cfg) {
        PlayerStats ps = byName.get(name.toLowerCase(Locale.ROOT));
        if (ps == null) return null;
        long ttl = (ps.verified ? cfg.cacheTtlSeconds : cfg.unverifiedTtlSeconds) * 1000L;
        return (now - ps.fetchedAt <= ttl) ? ps : null;
    }

    public void put(PlayerStats ps) {
        byName.put(ps.name.toLowerCase(Locale.ROOT), ps);
    }

    public Collection<PlayerStats> all() {
        return byName.values();
    }

    public int size() {
        return byName.size();
    }

    public void clear() {
        byName.clear();
    }
}
