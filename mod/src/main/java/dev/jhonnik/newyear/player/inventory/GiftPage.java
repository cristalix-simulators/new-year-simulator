package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearTexture;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.GiftSelectionManager;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.input.MouseClickEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public class GiftPage extends SelectablePage<Gift> {

    private final InventoryMenu inventoryMenu;
    private final GiftSelectionManager selectionManager;

    public GiftPage(InventoryMenu menu, GiftSelectionManager selectionManager) {
        super(menu, Gift.SECTION, NewYearI18n.COMMON_GIFTS);

        this.inventoryMenu = menu;
        this.selectionManager = selectionManager;

        iconElement.getDisplay()
                .setTexture(NewYearTexture.INVENTORY_GIFT)
                .setSize(new V3(48, 48));

        emptyTextElement.setValue(NewYearI18n.PLAYER_GIFT_PAGE_EMPTY);

        setSelectionEnabled(false);
        setDeletionEnabled(true);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<Gift> createElement(Gift gift) {
        SelectableItemElement<Gift> element = new SelectableItemElement<>(this, gift);

        element.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (Enginex.getPlayer() == null || !Enginex.getPlayer().getUniqueID().equals(inventoryMenu.getPlayerId())) {
                return;
            }

            if (selectionManager.isPending()) {
                return;
            }

            if (element.isMarkedForDeletion()) {
                inventoryMenu.raiseError(NewYearI18n.PLAYER_GIFT_PAGE_UNMARK_DELETE_FIRST);
                return;
            }

            selectionManager.select(element.getItem(), inventoryMenu);
        });

        element.setSelected(
                Enginex.getPlayer() != null
                        && Enginex.getPlayer().getUniqueID().equals(inventoryMenu.getPlayerId())
                        && selectionManager.isSelected(element.getItem())
        );

        element.registerEvent(PreTransformEvent.class, event -> {
            boolean selected = Enginex.getPlayer() != null
                    && Enginex.getPlayer().getUniqueID().equals(inventoryMenu.getPlayerId())
                    && selectionManager.isSelected(element.getItem());

            if (element.isSelected() != selected) {
                element.setSelected(selected);
            }
        });

        element.registerEvent(MouseClickEvent.class, event -> {
            if (event.getMouse() == 0 && element.isSelected()) {
                element.fireEvent(new ButtonLeftActionEvent(element));
            }
        });

        return element;
    }
}
