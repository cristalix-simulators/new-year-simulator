package dev.jhonnik.newyear.gift.storage;

import dev.jhonnik.newyear.NewYearChannel;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import gg.cristalix.enginex.Enginex;

public class GiftStorageMenuManager implements Bean {

    private final GiftStorageMenu menu = new GiftStorageMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                GiftStoragePayload.class,
                NewYearChannel.OPEN_GIFT_STORAGE,
                this::open
        );
    }

    private void open(GiftStoragePayload payload) {
        boolean alreadyOpened = Enginex.getCurrentScreen() == menu;

        menu.setPayload(payload);

        if (!alreadyOpened) {
            menu.open();
        }
    }
}