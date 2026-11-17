package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearTexture;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ToyPage extends SelectablePage<Toy> {

    public ToyPage(InventoryMenu menu) {
        super(menu, Toy.SECTION, NewYearI18n.COMMON_TOYS);

        iconElement.getDisplay()
                .setTexture(NewYearTexture.INVENTORY_TOYS)
                .setSize(new V3(48, 48));

        emptyTextElement.setValue(NewYearI18n.PLAYER_TOY_PAGE_EMPTY);

        setSelectionEnabled(false);
        setDeletionEnabled(true);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<Toy> createElement(Toy toy) {
        return new SelectableItemElement<>(this, toy);
    }
}
