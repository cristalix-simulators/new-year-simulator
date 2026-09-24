package dev.jhonnik.newyear.wrappingpaper.button;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class ClickWrappingPaperCraftButtonPayloadListener
        implements PayloadListener<ClickWrappingPaperCraftButtonPayload> {

    private final WrappingPaperCraftButtonManager buttonManager;

    public ClickWrappingPaperCraftButtonPayloadListener(WrappingPaperCraftButtonManager buttonManager) {
        this.buttonManager = buttonManager;
    }

    @Override
    public @NotNull String getChannel() {
        return NewYearChannel.CLICK_WRAPPING_PAPER_CRAFT_BUTTON;
    }

    @Override
    public void onMessage(
            @NotNull Player bukkitPlayer,
            @NonNull ClickWrappingPaperCraftButtonPayload payload
    ) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player == null || payload.getButtonId() == null) {
            return;
        }

        buttonManager.getButton(payload.getButtonId()).ifPresent(button -> button.click(player));
    }
}