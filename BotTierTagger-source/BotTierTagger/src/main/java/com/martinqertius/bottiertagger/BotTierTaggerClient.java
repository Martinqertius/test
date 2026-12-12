package com.martinqertius.bottiertagger;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;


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

    public static String getSelectedMode() {
        return BotTierTaggerConfig.mode;
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("bottier")
                .then(ClientCommandManager.literal("mode")
                    .then(ClientCommandManager.argument("mode", StringArgumentType.word())
                        .suggests((context, builder) -> CommandSource.suggestMatching(TierDataManager.MODES, builder))
                        .executes(context -> {
                            String requested = StringArgumentType.getString(context, "mode");
                            String mode = TierDataManager.canonicalMode(requested);
                            if (mode == null) {
                                sendMessage("Unknown mode. Available: " + String.join(", ", TierDataManager.MODES));
                                return 0;
                            }
                            BotTierTaggerConfig.mode = mode;
                            BotTierTaggerConfig.save();
                            sendMessage("Showing " + mode + " tiers above player names.");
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
                    sendMessage("Mode: " + BotTierTaggerConfig.mode
                        + " | Tags: " + (BotTierTaggerConfig.enabled ? "ON" : "OFF")
                        + " | Players loaded: " + TierDataManager.getPlayerCount()
                        + " | Last update: " + updated);
                    String error = TierDataManager.getLastError();
                    if (error != null && !error.isBlank()) {
                        sendMessage("Last download error: " + error);
                    }
                    return 1;
                }))));
    }

    private static void sendMessage(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(Text.literal("[Bot Tiers] " + message), false);
        }
    }
}
