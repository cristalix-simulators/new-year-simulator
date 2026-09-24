package dev.jhonnik.newyear.gift.craft.menu;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.gift.craft.GiftCraftFinishedPayload;
import dev.jhonnik.newyear.gift.craft.GiftCraftMenuPayload;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import gg.cristalix.enginex.Enginex;

public final class GiftCraftMenuManager implements Bean {

    private final GiftCraftMenu menu = new GiftCraftMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                GiftCraftMenuPayload.class,
                NewYearChannel.OPEN_GIFT_CRAFT_MENU,
                this::open
        );

        MessageService.registerListener(
                GiftCraftMenuPayload.class,
                NewYearChannel.UPDATE_GIFT_CRAFT_MENU,
                this::update
        );

        MessageService.registerListener(
                GiftCraftFinishedPayload.class,
                NewYearChannel.GIFT_CRAFT_FINISHED,
                this::finish
        );
    }

    private void open(GiftCraftMenuPayload payload) {
        boolean alreadyOpened = Enginex.getCurrentScreen() == menu;

        menu.setPayload(payload);

        if (!alreadyOpened) {
            menu.open();
        }
    }

    private void update(GiftCraftMenuPayload payload) {
        if (Enginex.getCurrentScreen() != menu || payload == null || !menu.hasSession(payload.getSessionId())) {
            return;
        }

        menu.setPayload(payload);
    }

    private void finish(GiftCraftFinishedPayload payload) {
        if (Enginex.getCurrentScreen() != menu || payload == null || !menu.hasSession(payload.getSessionId())) {
            return;
        }

        menu.finish(payload);
    }
}