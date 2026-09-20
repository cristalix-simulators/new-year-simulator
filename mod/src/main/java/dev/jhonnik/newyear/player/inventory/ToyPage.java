package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.NewYearTexture;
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
        super(menu, Toy.SECTION, "Игрушки");

        iconElement.getDisplay()
                .setTexture(NewYearTexture.INVENTORY_GIFT)
                .setSize(new V3(48, 48));

        emptyTextElement.setValue("У Вас пока нет игрушек");

        setSelectionEnabled(false);
        setDeletionEnabled(false);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<Toy> createElement(Toy toy) {
        return new SelectableItemElement<>(this, toy);
    }

    @Override
    protected List<Toy> sort(Collection<Toy> toys) {
        return toys.stream()
                .sorted(
                        HasRarityElement.RARITY_DESC_COMPARATOR
                                .thenComparing(
                                        item -> ((Toy) item).getCondition(),
                                        Comparator.reverseOrder()
                                )
                                .thenComparing(
                                        Comparator.comparingDouble(
                                                item -> ((Toy) item).getWeight()
                                        ).reversed()
                                ).thenComparing(
                                        item -> ((Toy) item).getDisplayName()
                                )
                )
                .collect(Collectors.toList());
    }
}
