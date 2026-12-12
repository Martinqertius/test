package com.martinqertius.bottiertagger;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            TierDataManager.refreshNow();
            if (client.player != null) {
                client.player.sendMessage(Text.literal("[Bot Tiers] Joined server: checking online players and syncing their best tiers..."), false);
            }
        });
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
            if (tier == null || tier.isBlank()) {
                sendMessage(mode + ": Unranked");
            } else {
                sendMessage(Text.literal("[Bot Tiers] " + mode + ": ").append(tierText(tier)));
            }
        }
        TierDataManager.BestTier best = TierDataManager.getBestTier(playerName);
        if (best == null) {
            sendMessage("Best tier: Unranked");
        } else {
            sendMessage(Text.literal("[Bot Tiers] Best tier: ")
                .append(tierText(best.tier()))
                .append(Text.literal(" " + iconFor(best.mode()))));
        }
    }

    private static Text tierText(String tier) {
        return Text.literal(tier)
            .setStyle(net.minecraft.text.Style.EMPTY
                .withColor(net.minecraft.text.TextColor.fromRgb(colorFor(tier)))
                .withBold(true));
    }

    private static int colorFor(String tier) {
        return switch (tier) {
            case "HT1" -> 0xE7A904;
            case "LT1" -> 0xBF972C;
            case "HT2" -> 0x8B96AB;
            case "LT2" -> 0x9198A5;
            case "HT3" -> 0xC67421;
            case "LT3" -> 0xA9743E;
            case "HT4" -> 0x37976B;
            case "LT4" -> 0x488669;
            case "HT5" -> 0x5178C1;
            case "LT5" -> 0x647EAE;
            default -> 0xFFFFFF;
        };
    }

    private static String iconFor(String mode) {
        return switch (mode) {
            case "Cpvp" -> "💎";
            case "Axe" -> "🪓";
            case "Sword" -> "⚔";
            case "UHC" -> "🍎";
            case "Npot", "Pot" -> "🧪";
            case "SMP" -> "⛏";
            case "Mace" -> "🔨";
            default -> "•";
        };
    }

    private static void sendMessage(String message) {
        sendMessage(Text.literal("[Bot Tiers] " + message));
    }

    private static void sendMessage(Text message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(message, false);
        }
    }
}
