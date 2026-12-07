package dev.jhonnik.newyear.fortune.listener;

import dev.jhonnik.newyear.fortune.FortuneWheelPayload;
import dev.jhonnik.newyear.fortune.FortuneWheelService;
import dev.matswuuu.message.PayloadListener;
import lombok.NonNull;
import org.bukkit.entity.Player;

public class FortuneWheelListener implements PayloadListener<FortuneWheelPayload.Request> {

    private final FortuneWheelService fortuneWheelService;

    public FortuneWheelListener(FortuneWheelService fortuneWheelService) {
        this.fortuneWheelService = fortuneWheelService;
    }

    @Override
    public @NonNull String getChannel() {
        return FortuneWheelPayload.REQUEST_CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player player, FortuneWheelPayload.@NonNull Request request) {
        fortuneWheelService.handle(player, request);
    }

}
