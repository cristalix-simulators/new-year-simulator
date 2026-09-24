package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.NewYearTexture;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.tree.Wood;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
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
    protected List<NewYearResourceObject> sort(
            Collection<NewYearResourceObject> resourceObjects
    ) {
        return resourceObjects.stream()
                .sorted(
                        Comparator.comparingInt(this::getLevel)
                                .reversed()
                                .thenComparingInt(this::getTypeOrder)
                                .thenComparing(HasRarityElement.RARITY_DESC_COMPARATOR)
                                .thenComparing(NewYearResourceObject::getDisplayName)
                )
                .collect(Collectors.toList());
    }

    private int getTypeOrder(NewYearResourceObject resource) {
        if (resource instanceof Flower) return 0;
        if (resource instanceof Wood) return 1;
        if (resource instanceof Paint) return 2;
        if (resource instanceof WrappingPaper) return 3;
        if (resource instanceof Paper) return 4;

        return Integer.MAX_VALUE;
    }

    private int getLevel(NewYearResourceObject resource) {
        if (resource instanceof LevelledGameObject) {
            return ((LevelledGameObject) resource).getLevel();
        }

        return 1;
    }
}
