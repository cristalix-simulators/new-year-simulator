package dev.jhonnik.newyear.toy.machine.listener;

import dev.jhonnik.newyear.toy.machine.ToyMachineMenuPayload;
import dev.jhonnik.newyear.toy.machine.ToyMachineService;
import dev.matswuuu.message.PayloadListener;
import lombok.NonNull;
import org.bukkit.entity.Player;

public class ToyMachineMenuListener implements PayloadListener<ToyMachineMenuPayload.Request> {

    private final ToyMachineService toyMachineService;

    public ToyMachineMenuListener(ToyMachineService toyMachineService) {
        this.toyMachineService = toyMachineService;
    }

    @Override
    public @NonNull String getChannel() {
        return ToyMachineMenuPayload.ACTION;
    }

    @Override
    public void onMessage(@NonNull Player player, ToyMachineMenuPayload.@NonNull Request request) {
        toyMachineService.handle(player, request);
    }

}
