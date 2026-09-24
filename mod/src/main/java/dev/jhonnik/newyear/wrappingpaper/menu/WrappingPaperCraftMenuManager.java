package dev.jhonnik.newyear.wrappingpaper.menu;

import dev.jhonnik.newyear.NewYearChannel;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.Enginex;

public final class WrappingPaperCraftMenuManager implements Bean {

    private final WrappingPaperCraftMenu menu = new WrappingPaperCraftMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                WrappingPaperCraftMenuPayload.class,
                NewYearChannel.OPEN_WRAPPING_PAPER_CRAFT_MENU,
                this::open
        );

        MessageService.registerListener(
                WrappingPaperCraftMenuPayload.class,
                NewYearChannel.UPDATE_WRAPPING_PAPER_CRAFT_MENU,
                this::update
        );
    }

    private void open(WrappingPaperCraftMenuPayload payload) {
        boolean alreadyOpened = Enginex.getCurrentScreen() == menu;

        String selectedResultName = alreadyOpened ? menu.getSelectedResultName() : null;

        BigNumber selectedAmount = alreadyOpened ? menu.getSelectedAmount() : new BigNumber(1);

        menu.setPayload(
                payload,
                selectedResultName,
                selectedAmount
        );

        if (!alreadyOpened) {
            menu.open();
        }
    }

    private void update(WrappingPaperCraftMenuPayload payload) {
        if (Enginex.getCurrentScreen() != menu) {
            return;
        }

        menu.setPayload(
                payload,
                menu.getSelectedResultName(),
                menu.getSelectedAmount()
        );
    }
}