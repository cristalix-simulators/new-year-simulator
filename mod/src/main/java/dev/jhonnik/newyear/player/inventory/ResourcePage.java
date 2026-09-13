package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.NewYearTexture;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ResourcePage extends SelectablePage<NewYearResourceObject> {

    public ResourcePage(InventoryMenu menu) {
        super(menu, NewYearResourceObject.SECTION, "Ресурсы");
        iconElement.getDisplay()
                .setTexture(NewYearTexture.INVENTORY_RESOURCES)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue("У Вас пока нет ресурсов");

        setSelectionEnabled(false);
        setDeletionEnabled(false);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<NewYearResourceObject> createElement(NewYearResourceObject resourceObject) {
        return new SelectableItemElement<>(this, resourceObject);
    }

    @Override
    protected List<NewYearResourceObject> sort(Collection<NewYearResourceObject> resourceObjects) {
        return resourceObjects.stream()
                .sorted(Comparator
                        .comparingInt(this::getRarityOrder)
                        .thenComparing(NewYearResourceObject::getDisplayName))
                .collect(Collectors.toList());
    }

    private int getRarityOrder(NewYearResourceObject resourceObject) {
        if (resourceObject instanceof HasRarity) {
            return ((HasRarity) resourceObject).getRarity().ordinal();
        }

        return Integer.MAX_VALUE;
    }
}
