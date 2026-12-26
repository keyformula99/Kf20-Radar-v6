package com.kf20.radar.api;

import com.kf20.radar.config.ModConfig;
import com.kf20.radar.core.PlayerStats;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Async HTTP client for the community-documented PikaNetwork stats endpoint.
 *
 * - All network I/O happens on a dedicated daemon thread; results are handed
 *   to a thread-safe sink that the client tick drains on the main thread.
 * - Duplicate requests for the same player are dropped while one is in flight.
 * - Requests are throttled (minimum interval) to stay polite and avoid
 *   tripping rate limits.
 * - No API keys are hardcoded. If the user fills in apiKeyHeader/apiKey in
 *   the config GUI, that header is attached; otherwise nothing is sent.
 */
public class PikaApiClient {

    private final ModConfig cfg;
    private final Consumer<PlayerStats> sink; // called from worker thread

    private final Set<String> inFlight = ConcurrentHashMap.newKeySet();
    private final ExecutorService pool = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "KF20-Radar-HTTP");
        t.setDaemon(true);
        return t;
    });

    private long lastRequestAt = 0L;

    public PikaApiClient(ModConfig cfg, Consumer<PlayerStats> sink) {
        this.cfg = cfg;
        this.sink = sink;
    }

    /** @return true if a lookup was scheduled, false if skipped (in flight / disabled). */
    public boolean lookup(String name) {
        if (!cfg.apiEnabled) {
            sink.accept(PlayerStats.unverified(name, "API disabled in settings"));
            return false;
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (!inFlight.add(key)) {
            return false; // duplicate request - one is already running
        }
        pool.submit(() -> {
            try {
                perform(name);
            } catch (Throwable t) {
                sink.accept(PlayerStats.unverified(name, "lookup failed (" + t.getClass().getSimpleName() + ")"));
            } finally {
                inFlight.remove(key);
            }
        });
        return true;
    }

    private void perform(String name) throws Exception {
        throttle();

        String base = (cfg.apiBaseUrl == null || cfg.apiBaseUrl.trim().isEmpty())
                ? ModConfig.DEFAULT_API_BASE : cfg.apiBaseUrl.trim();
        String encoded = URLEncoder.encode(name, "UTF-8");
        String url = base.contains("{player}") ? base.replace("{player}", encoded) : base + encoded;

        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("User-Agent", "KF20Radar/" + "1.0" + " (Minecraft Forge 1.8.9 stats overlay)");
        if (cfg.apiKeyHeader != null && !cfg.apiKeyHeader.trim().isEmpty()
                && cfg.apiKey != null && !cfg.apiKey.trim().isEmpty()) {
            conn.setRequestProperty(cfg.apiKeyHeader.trim(), cfg.apiKey.trim());
        }

        int code = conn.getResponseCode();
        if (code == HttpURLConnection.HTTP_OK) {
            String body = readAll(conn.getInputStream());
            sink.accept(ApiResponseParser.parse(name, body));
        } else if (code == HttpURLConnection.HTTP_NOT_FOUND) {
            sink.accept(PlayerStats.unverified(name, "no public profile found (HTTP 404)"));
        } else if (code == 429) {
            sink.accept(PlayerStats.unverified(name, "API rate limited (HTTP 429)"));
        } else {
            sink.accept(PlayerStats.unverified(name, "API unavailable (HTTP " + code + ")"));
        }
    }

    private void throttle() {
        long minGap = Math.max(250L, cfg.requestIntervalMs);
        long wait = lastRequestAt + minGap - System.currentTimeMillis();
        if (wait > 0L) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
        lastRequestAt = System.currentTimeMillis();
    }

    private static String readAll(InputStream in) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        } finally {
            reader.close();
        }
        return sb.toString();
    }
}
