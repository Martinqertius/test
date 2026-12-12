package com.martinqertius.bottiertagger.mixin;

import com.martinqertius.bottiertagger.BotTierTaggerClient;
import com.martinqertius.bottiertagger.TierDataManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.PlayerLikeEntity;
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

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
    private static final Pattern OLD_TAG = Pattern.compile("^(?:\\[(?:HT|LT)[1-5]\\]\\s+|(?:HT|LT)[1-5]\\s+.+?\\s+\\|\\s*)");

    // Add the tier after vanilla has finished preparing the player's render state.
    // This is more reliable than changing the name at the start of the label-render method,
    // where other nametag mods may also modify the same state.
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void botTierTagger$addTierToNameTag(
        PlayerLikeEntity player,
        PlayerEntityRenderState state,
        float tickProgress,
        CallbackInfo callbackInfo
    ) {
        if (state.displayName == null) return;

        Text originalName = withoutExistingTierTag(state.displayName);
        state.displayName = originalName;

        if (!BotTierTaggerClient.isEnabled()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || state.id == client.player.getId()) return;
        if (state.playerName == null) return;

        String username = state.playerName.getString();
        TierDataManager.BestTier best = TierDataManager.getBestTier(username);
        if (best == null) return;

        String tier = best.tier();
        MutableText tierPrefix = Text.literal(tier)
            .setStyle(Style.EMPTY.withColor(TextColor.fromRgb(colorFor(tier))).withBold(true))
            .append(Text.literal(" " + iconFor(best.mode()) + " | "));
        state.displayName = tierPrefix.append(originalName);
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
            case "Sword" -> "⚔️";
            case "UHC" -> "❤️";
            case "Npot", "Pot" -> "🧪";
            case "SMP" -> "⛏️";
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