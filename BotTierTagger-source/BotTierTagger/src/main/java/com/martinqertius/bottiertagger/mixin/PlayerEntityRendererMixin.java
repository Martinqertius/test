package com.martinqertius.bottiertagger.mixin;

import com.martinqertius.bottiertagger.BotTierTaggerClient;
import com.martinqertius.bottiertagger.TierDataManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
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

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
    private static final Pattern OLD_TAG = Pattern.compile("^\\[(?:HT|LT)[1-5]\\]\\s+");

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"))
    private void botTierTagger$addTierToNameTag(
        PlayerEntityRenderState state,
        MatrixStack matrices,
        OrderedRenderCommandQueue queue,
        CameraRenderState cameraRenderState,
        CallbackInfo callbackInfo
    ) {
        if (state.displayName == null) return;

        // Render states can be reused between frames. Remove a tag from the previous
        // frame first so changing modes or hiding tags never leaves an old tier behind.
        Text originalName = withoutExistingTierTag(state.displayName);
        state.displayName = originalName;

        if (!BotTierTaggerClient.isEnabled()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || state.id == client.player.getId()) return;
        if (state.playerName == null) return;

        String username = state.playerName.getString();
        String tier = TierDataManager.getTier(username, BotTierTaggerClient.getSelectedMode());
        if (tier == null) return;

        MutableText tierPrefix = Text.literal("[" + tier + "] ")
            .setStyle(Style.EMPTY.withColor(TextColor.fromRgb(colorFor(tier))).withBold(true));
        state.displayName = tierPrefix.append(originalName);
    }

    private static Text withoutExistingTierTag(Text name) {
        String currentText = name.getString();
        Matcher matcher = OLD_TAG.matcher(currentText);
        return matcher.find() ? Text.literal(currentText.substring(matcher.end())) : name.copy();
    }

    private static int colorFor(String tier) {
        if (tier.endsWith("1")) return 0xD4A017;
        if (tier.endsWith("2")) return 0x8E97A8;
        if (tier.endsWith("3")) return 0xB8742F;
        if (tier.endsWith("4")) return 0x3F8F6A;
        return 0x5A7BB8;
    }
}
