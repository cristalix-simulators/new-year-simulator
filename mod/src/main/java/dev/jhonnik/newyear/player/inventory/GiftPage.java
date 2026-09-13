package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.NewYearTexture;
import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class GiftPage extends SelectablePage<Gift> {

    public GiftPage(InventoryMenu menu) {
        super(menu, Gift.SECTION, "Подарки");

        iconElement.getDisplay()
                .setTexture(NewYearTexture.INVENTORY_GIFT)
                .setSize(new V3(48, 48));

        emptyTextElement.setValue("У Вас пока нет подарков");

        setSelectionEnabled(false);
        setDeletionEnabled(false);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<Gift> createElement(Gift gift) {
        return new SelectableItemElement<>(this, gift);
    }

    @Override
    protected List<Gift> sort(Collection<Gift> gifts) {
        return gifts.stream()
                .sorted(Comparator
                        .comparingInt(
                                (Gift gift) -> gift.getRarity().ordinal()
                        )
                        .thenComparing(
                                Gift::getFinalPrice
                        )
                )
                .collect(Collectors.toList());
    }
}
