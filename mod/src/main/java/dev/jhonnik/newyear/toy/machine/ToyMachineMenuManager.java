package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import gg.cristalix.enginex.Enginex;

public final class ToyMachineMenuManager implements Bean {
    private final ToyMachineMenu menu = new ToyMachineMenu();

    @Override
    public void init() {
        MessageService.registerListener(ToyMachineMenuPayload.View.class, ToyMachineMenuPayload.OPEN,
        view -> Enginex.getMinecraft().execute(() -> {
            menu.setView(view);
            if (Enginex.getCurrentScreen() != menu) {
                menu.open();
            }
        }));
        MessageService.registerListener(ToyMachineMenuPayload.View.class, ToyMachineMenuPayload.UPDATE,
                view -> Enginex.getMinecraft().execute(() -> {
                    if (Enginex.getCurrentScreen() == menu && menu.hasSession(view.getSessionId())) {
                        menu.setView(view);
                    }
        }));
    }
}
