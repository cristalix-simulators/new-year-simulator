package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.View;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import gg.cristalix.enginex.Enginex;

public final class GiftUpgradeMenuManager implements Bean {

    private final GiftUpgradeMenu menu = new GiftUpgradeMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                View.class,
                GiftUpgradePayload.OPEN,
                menu::openWith
        );

        MessageService.registerListener(
                View.class,
                GiftUpgradePayload.UPDATE,
                payload -> {
                    if (Enginex.getCurrentScreen() == menu) {
                        menu.accept(payload);
                    }
                }
        );
    }
}