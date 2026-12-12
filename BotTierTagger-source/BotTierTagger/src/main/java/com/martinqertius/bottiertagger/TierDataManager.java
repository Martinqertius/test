package com.martinqertius.bottiertagger;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class TierDataManager {
    public static final String DATA_URL = "https://martinqertius.github.io/Bot-tiers/data.json";
    public static final String[] MODES = {"Overall", "Cpvp", "Axe", "Sword", "UHC", "Npot", "Pot", "SMP", "Mace"};

    private static final String[] TIER_ORDER = {"HT1", "LT1", "HT2", "LT2", "HT3", "LT3", "HT4", "LT4", "HT5", "LT5"};
    private static final Set<String> VALID_TIERS = Set.of(TIER_ORDER);
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build();
    private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "BotTierTagger-WebsiteSync");
        thread.setDaemon(true);
        return thread;
    });
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter
        .ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.systemDefault());

    private static volatile Map<String, PlayerTiers> players = Map.of();
    private static volatile Instant lastUpdated;
    private static volatile String lastError = "";
    private static volatile boolean started;

    private TierDataManager() {
    }

    public static synchronized void start() {
        if (started) return;
        started = true;
        EXECUTOR.scheduleAtFixedRate(TierDataManager::download, 0, 5, TimeUnit.MINUTES);
    }

    public static void refreshNow() {
        start();
        EXECUTOR.execute(TierDataManager::download);
    }

    public static Map<String, String> getPlayerTiers(String playerName) {
        if (playerName == null) return null;
        PlayerTiers entry = players.get(playerName.toLowerCase(Locale.ROOT));
        return entry == null ? null : entry.tiers();
    }

    public static String getDisplayName(String playerName) {
        if (playerName == null) return null;
        PlayerTiers entry = players.get(playerName.toLowerCase(Locale.ROOT));
        return entry == null ? null : entry.displayName();
    }

    public static BestTier getBestTier(String playerName) {
        if (playerName == null) return null;
        PlayerTiers entry = players.get(playerName.toLowerCase(Locale.ROOT));
        if (entry == null) return null;

        String bestTier = null;
        String bestMode = null;
        int bestRank = TIER_ORDER.length;

        // Skip Overall: it is an average, not an individual game-mode tier.
        for (int i = 1; i < MODES.length; i++) {
            String mode = MODES[i];
            String tier = entry.tiers().get(mode);
            if (tier == null) continue;

            for (int rank = 0; rank < TIER_ORDER.length; rank++) {
                if (TIER_ORDER[rank].equals(tier) && rank < bestRank) {
                    bestTier = tier;
                    bestMode = mode;
                    bestRank = rank;
                    break;
                }
            }
        }

        return bestTier == null ? null : new BestTier(bestTier, bestMode);
    }

    public record BestTier(String tier, String mode) {
    }

    public static int getPlayerCount() {
        return players.size();
    }

    public static String getLastError() {
        return lastError;
    }

    public static String getLastUpdatedText() {
        Instant value = lastUpdated;
        return value == null ? "not yet" : TIME_FORMAT.format(value);
    }

    public static String canonicalMode(String input) {
        if (input == null) return null;
        for (String mode : MODES) {
            if (mode.toLowerCase(Locale.ROOT).equals(input.toLowerCase(Locale.ROOT))) {
                return mode;
            }
        }
        return null;
    }

    private static void download() {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(DATA_URL))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "Bot-Tier-Tagger/1.0.0")
                .header("Accept", "application/json")
                .GET()
                .build();

            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                lastError = "Website returned HTTP " + response.statusCode();
                return;
            }

            Map<String, PlayerTiers> parsed = parse(response.body());
            if (parsed.isEmpty()) {
                lastError = "The website data was empty or had an unexpected format.";
                return;
            }

            players = Map.copyOf(parsed);
            lastUpdated = Instant.now();
            lastError = "";
        } catch (Exception exception) {
            String message = exception.getMessage();
            lastError = message == null || message.isBlank()
                ? exception.getClass().getSimpleName()
                : message;
        }
    }

    private static Map<String, PlayerTiers> parse(String json) {
        JsonElement rootElement = JsonParser.parseString(json);
        if (!rootElement.isJsonObject()) {
            throw new IllegalStateException("Bot Tiers data must be a JSON object.");
        }

        JsonObject root = rootElement.getAsJsonObject();
        if (!root.has("P") || !root.get("P").isJsonArray()) {
            throw new IllegalStateException("The Bot Tiers JSON does not contain the expected P player list.");
        }

        JsonArray list = root.getAsJsonArray("P");
        Map<String, PlayerTiers> parsed = new HashMap<>();
        for (JsonElement element : list) {
            if (!element.isJsonObject()) continue;
            JsonObject player = element.getAsJsonObject();
            if (!player.has("name") || !player.get("name").isJsonPrimitive()) continue;
            String name = player.get("name").getAsString().trim();
            if (name.isEmpty() || !player.has("t") || !player.get("t").isJsonObject()) continue;

            JsonObject tierObject = player.getAsJsonObject("t");
            Map<String, String> modeTiers = new HashMap<>();
            for (String mode : MODES) {
                if (!tierObject.has(mode) || !tierObject.get(mode).isJsonPrimitive()) continue;
                String tier = tierObject.get(mode).getAsString().trim().toUpperCase(Locale.ROOT);
                if (VALID_TIERS.contains(tier)) {
                    modeTiers.put(mode, tier);
                }
            }
            if (!modeTiers.isEmpty()) {
                modeTiers.put("Overall", calculateOverallTier(modeTiers));
                parsed.put(name.toLowerCase(Locale.ROOT), new PlayerTiers(name, Map.copyOf(modeTiers)));
            }
        }
        return parsed;
    }

    // The website calculates Overall from the eight game modes; it is not stored in data.json.
    private static String calculateOverallTier(Map<String, String> modeTiers) {
        int points = 0;
        int ratedModes = 0;
        for (String mode : MODES) {
            if ("Overall".equals(mode)) continue;
            String tier = modeTiers.get(mode);
            if (tier == null) continue;
            for (int i = 0; i < TIER_ORDER.length; i++) {
                if (TIER_ORDER[i].equals(tier)) {
                    points += i;
                    ratedModes++;
                    break;
                }
            }
        }
        int totalModes = MODES.length - 1;
        points += (totalModes - ratedModes) * TIER_ORDER.length;
        int index = (int) Math.ceil((double) points / totalModes - 0.5);
        index = Math.max(0, Math.min(index, TIER_ORDER.length - 1));
        return TIER_ORDER[index];
    }

    private record PlayerTiers(String displayName, Map<String, String> tiers) {
    }
}
