package dev.jhonnik.newyear.gift.craft.button;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import jakarta.validation.constraints.NotNull;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public class ClickGiftCraftButtonPayloadListener implements PayloadListener<ClickGiftCraftButtonPayload> {

    private final GiftCraftButtonManager buttonManager;

    public ClickGiftCraftButtonPayloadListener(GiftCraftButtonManager buttonManager) {
        this.buttonManager = buttonManager;
    }

    @Override
    public @NonNull String getChannel() {
        return NewYearChannel.CLICK_GIFT_CRAFT_BUTTON;
    }

    @Override
    public void onMessage(@NotNull Player bukkitPlayer, @NonNull ClickGiftCraftButtonPayload payload) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || payload.getButtonId() == null) {
            return;
        }

        buttonManager.click(player, payload.getButtonId());
    }
}