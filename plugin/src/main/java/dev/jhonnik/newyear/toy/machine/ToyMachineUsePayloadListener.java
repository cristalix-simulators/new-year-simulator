package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import jakarta.validation.constraints.NotNull;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public class ToyMachineUsePayloadListener implements PayloadListener<ToyMachineUsePayload> {

    private final ToyMachineService toyMachineService;

    public ToyMachineUsePayloadListener(ToyMachineService toyMachineService) {
        this.toyMachineService = toyMachineService;
    }

    @Override
    public @NonNull String getChannel() {
        return ToyMachineUsePayload.CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player player, @NonNull ToyMachineUsePayload payload) {
        if (payload.getMachineId() == null) {
            return;
        }

        NewYearPlayer simulatorPlayer = player.getBungeePlayer();

        if (simulatorPlayer == null) {
            return;
        }

        toyMachineService.open(simulatorPlayer, payload.getMachineId());
    }
}
