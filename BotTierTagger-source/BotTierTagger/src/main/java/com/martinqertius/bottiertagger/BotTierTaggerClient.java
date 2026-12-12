package com.martinqertius.bottiertagger;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import java.util.Map;


public final class BotTierTaggerClient implements ClientModInitializer {
    public static final String MOD_ID = "bottiertagger";

    @Override
    public void onInitializeClient() {
        BotTierTaggerConfig.load();
        TierDataManager.start();
        registerCommands();
    }

    public static boolean isEnabled() {
        return BotTierTaggerConfig.enabled;
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("bottier")
                .then(ClientCommandManager.literal("search")
                    .then(ClientCommandManager.argument("player", StringArgumentType.word()).executes(context -> {
                        String playerName = StringArgumentType.getString(context, "player");
                        showPlayerTiers(playerName);
                        return 1;
                    })))
                .then(ClientCommandManager.literal("reload").executes(context -> {
                    TierDataManager.refreshNow();
                    sendMessage("Refreshing tiers from your Bot Tiers website...");
                    return 1;
                }))
                .then(ClientCommandManager.literal("hide").executes(context -> {
                    BotTierTaggerConfig.enabled = false;
                    BotTierTaggerConfig.save();
                    sendMessage("Tier tags hidden.");
                    return 1;
                }))
                .then(ClientCommandManager.literal("show").executes(context -> {
                    BotTierTaggerConfig.enabled = true;
                    BotTierTaggerConfig.save();
                    sendMessage("Tier tags enabled.");
                    return 1;
                }))
                .then(ClientCommandManager.literal("status").executes(context -> {
                    String updated = TierDataManager.getLastUpdatedText();
                    sendMessage("Best-tier tags | Tags: " + (BotTierTaggerConfig.enabled ? "ON" : "OFF")
                        + " | Players loaded: " + TierDataManager.getPlayerCount()
                        + " | Last update: " + updated);
                    String error = TierDataManager.getLastError();
                    if (error != null && !error.isBlank()) {
                        sendMessage("Last download error: " + error);
                    }
                    return 1;
                }))));
    }

    private static void showPlayerTiers(String playerName) {
        Map<String, String> tiers = TierDataManager.getPlayerTiers(playerName);
        if (tiers == null) {
            sendMessage("Player '" + playerName + "' was not found. Try /bottier reload if the website data is outdated.");
            return;
        }

        String displayName = TierDataManager.getDisplayName(playerName);
        String shownName = displayName == null ? playerName : displayName;
        sendMessage("Tiers for " + shownName + ":");
        for (String mode : TierDataManager.MODES) {
            String tier = tiers.get(mode);
            sendMessage(mode + ": " + (tier == null ? "Unranked" : tier));
        }
        TierDataManager.BestTier best = TierDataManager.getBestTier(playerName);
        sendMessage("Best tier: " + (best == null ? "Unranked" : best.tier() + " " + iconFor(best.mode())));
    }

    private static String iconFor(String mode) {
        return switch (mode) {
            case "Cpvp" -> "💎";
            case "Axe" -> "🪓";
            case "Sword" -> "⚔";
            case "UHC" -> "♥";
            case "Npot", "Pot" -> "🧪";
            case "SMP" -> "⛏";
            case "Mace" -> "🔨";
            default -> "•";
        };
    }

    private static void sendMessage(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(Text.literal("[Bot Tiers] " + message), false);
        }
    }
}
