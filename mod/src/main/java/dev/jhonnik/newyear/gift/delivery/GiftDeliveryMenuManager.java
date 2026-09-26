package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import gg.cristalix.enginex.Enginex;

public class GiftDeliveryMenuManager implements Bean {

    private final GiftDeliveryMenu menu = new GiftDeliveryMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                OpenGiftDeliveryPayload.class,
                OpenGiftDeliveryPayload.CHANNEL,
                this::open
        );

        MessageService.registerListener(
                GiftDeliveryResultPayload.class,
                GiftDeliveryResultPayload.CHANNEL,
                this::handleResult
        );
    }

    private void open(OpenGiftDeliveryPayload payload) {
        boolean alreadyOpen = Enginex.getCurrentScreen() == menu;

        menu.setPayload(payload);

        if (!alreadyOpen) {
            menu.open();
        }
    }

    private void handleResult(GiftDeliveryResultPayload result) {
        if (Enginex.getCurrentScreen() == menu) {
            menu.handleResult(result);
        }
    }
}
