package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.NewYearTexture;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class OtherItemsPage extends SelectablePage<GameObject> {

    private static final String PAGE_ID = "other";

    private final ConfirmationModal confirmationModal;

    public OtherItemsPage(InventoryMenu menu) {
        super(menu, PAGE_ID, "Прочее");
        iconElement.getDisplay()
                .setTexture(NewYearTexture.INVENTORY_OTHER)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue("Здесь будут остальные Ваши предметы");

        ConfirmationElement confirmationElement = new ConfirmationElement();
        this.confirmationModal = new ConfirmationModal(confirmationElement);
        menu.addModal(confirmationModal);

        setSelectionEnabled(false);
        setDeletionEnabled(false);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<GameObject> createElement(GameObject gameObject) {
        SelectableItemElement<GameObject> element = new SelectableItemElement<>(this, gameObject);
        return element;
    }

    @Override
    protected List<GameObject> sort(Collection<GameObject> items) {
        return items.stream()
                .sorted(Comparator.comparing(o -> o.getClass().getName())
                        .thenComparing(o -> o instanceof HasRarity ? ((HasRarity) o).getRarity().ordinal() : 0))
                .collect(Collectors.toList());
    }
}
