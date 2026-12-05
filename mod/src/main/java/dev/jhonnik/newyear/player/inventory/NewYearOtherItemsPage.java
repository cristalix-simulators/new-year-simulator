package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.abuse.AbuseRouletteItem;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.OtherItemsPage;
import dev.matswuuu.simulator.player.SelectableItemElement;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;

public class NewYearOtherItemsPage extends OtherItemsPage {

    private final InventoryMenu menu;

    public NewYearOtherItemsPage(InventoryMenu menu) {
        super(menu);
        this.menu = menu;
    }

    @Override
    protected SelectableItemElement<GameObject> createElement(GameObject item) {
        SelectableItemElement<GameObject> element = super.createElement(item);
        if (item instanceof AbuseRouletteItem) {
            element.registerEvent(ButtonLeftActionEvent.class, event -> {
                confirmationModal.getElement().setMessage(NewYearI18n.ABUSE_ITEM_CONFIRM);
                confirmationModal.getElement().setOnClick(confirmed -> {
                    if (confirmed) {
                        menu.useItem(item.getName(), new BigNumber(1), this::refresh, this::refresh);
                    }
                });
                confirmationModal.open();
            });
        }
        return element;
    }
}
