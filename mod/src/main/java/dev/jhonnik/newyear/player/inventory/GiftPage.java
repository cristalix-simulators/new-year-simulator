package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearTexture;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftReservations;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class GiftPage extends SelectablePage<Gift> {

    private final InventoryMenu inventoryMenu;
    private final GiftReservations reservations;

    public GiftPage(InventoryMenu menu, GiftReservations reservations) {
        super(menu, Gift.SECTION, NewYearI18n.COMMON_GIFTS);

        this.inventoryMenu = menu;
        this.reservations = reservations;

        iconElement.getDisplay()
                .setTexture(NewYearTexture.INVENTORY_GIFT)
                .setSize(new V3(48, 48));

        emptyTextElement.setValue(NewYearI18n.PLAYER_GIFT_PAGE_EMPTY);

        setSelectionEnabled(false);
        setDeletionEnabled(true);
        setLockEnabled(false);
    }

    @Override
    public boolean isDeletable(Gift gift) {
        return !reservations.contains(inventoryMenu.getPlayerId(), gift) && super.isDeletable(gift);
    }

    @Override
    protected SelectableItemElement<Gift> createElement(Gift gift) {
        SelectableItemElement<Gift> element = new SelectableItemElement<>(this, gift);

        Text reservedBadge = new Text("\uE347")
                .setOriginAndAlign(Relative.TOP_RIGHT)
                .setPos(new V3(-5, 5))
                .setColor(Palette.YELLOW_LIGHT)
                .setInteractive(false)
                .setEnabled(reservations.contains(inventoryMenu.getPlayerId(), gift));
        element.addChild(reservedBadge);
        NewYearTooltips.itemWithNote(element, element::getItem, () ->
                reservations.contains(inventoryMenu.getPlayerId(), element.getItem())
                        ? NewYearI18n.SANTA_RESERVED_GIFT : null);

        element.registerEvent(PreTransformEvent.class, event ->
                reservedBadge.setEnabled(reservations.contains(inventoryMenu.getPlayerId(), element.getItem())));

        return element;
    }
}
