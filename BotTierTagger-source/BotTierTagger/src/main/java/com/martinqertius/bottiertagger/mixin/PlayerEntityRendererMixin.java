package com.martinqertius.bottiertagger.mixin;

import com.martinqertius.bottiertagger.BotTierTaggerClient;
import com.martinqertius.bottiertagger.TierDataManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(value = PlayerEntityRenderer.class, priority = 2000)
public abstract class PlayerEntityRendererMixin {
    private static final Pattern OLD_TAG = Pattern.compile("^(?:(?:HT|LT)[1-5]\\s+.+?\\s+\\|\\s*|\\[(?:HT|LT)[1-5]\\]\\s+)");

    // Modify the exact text immediately before Minecraft draws the player nameplate.
    @Inject(method = "renderLabelIfPresent", at = @At("TAIL"))
    private void botTierTagger$addTierToNameTag(
        PlayerEntityRenderState state,
        MatrixStack matrices,
        OrderedRenderCommandQueue queue,
        CameraRenderState cameraState,
        CallbackInfo callbackInfo
    ) {
        if (state.playerName == null) return;

        Text originalName = withoutExistingTierTag(state.playerName);
        state.playerName = originalName;

        if (!BotTierTaggerClient.isEnabled()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || state.id == client.player.getId()) return;

        // Resolve the real account name from the client world, not the rendered label.
        // Other mods may decorate or replace the visible name text.
        if (client.world == null) return;
        net.minecraft.entity.player.PlayerEntity player = client.world.getPlayerById(state.id);
        if (player == null) return;
        String username = player.getGameProfile().name();
        TierDataManager.BestTier best = TierDataManager.getBestTier(username);
        if (best == null) return;

        String tier = best.tier();
        MutableText prefix = Text.literal(tier)
            .setStyle(Style.EMPTY.withColor(TextColor.fromRgb(colorFor(tier))).withBold(true))
            .append(Text.literal(" " + iconFor(best.mode()) + " | "));
        state.playerName = prefix.append(originalName);
    }

    private static Text withoutExistingTierTag(Text name) {
        String currentText = name.getString();
        Matcher matcher = OLD_TAG.matcher(currentText);
        return matcher.find() ? Text.literal(currentText.substring(matcher.end())) : name.copy();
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
}
