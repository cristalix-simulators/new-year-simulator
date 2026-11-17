package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearTexture;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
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
        super(menu, NewYearResourceObject.SECTION, NewYearI18n.PLAYER_RESOURCE_PAGE_TITLE);
        iconElement.getDisplay()
                .setTexture(NewYearTexture.INVENTORY_RESOURCES)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue(NewYearI18n.PLAYER_RESOURCE_PAGE_EMPTY);

        setSelectionEnabled(false);
        setDeletionEnabled(false);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<NewYearResourceObject> createElement(NewYearResourceObject resourceObject) {
        return new SelectableItemElement<>(this, resourceObject);
    }
}
