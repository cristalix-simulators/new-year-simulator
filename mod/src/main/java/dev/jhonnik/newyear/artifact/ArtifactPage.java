package dev.jhonnik.newyear.artifact;

import dev.jhonnik.newyear.NewYearTexture;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.Arrays;
import java.util.List;

public class ArtifactPage extends SelectablePage<Artifact> {

    public ArtifactPage(InventoryMenu menu) {
        super(menu, Artifact.SECTION, NewYearI18n.ARTIFACT_PAGE_TITLE);
        iconElement.getDisplay()
                .setTexture(NewYearTexture.INVENTORY_ARTIFACT)
                .setSize(new V3(48, 48));
        MessageService.registerListener(ArtifactUpdatePayload.class, ArtifactUpdatePayload.CHANNEL, payload -> {
            for (SelectableItemElement<?> element : scroll.getChildren(SelectableItemElement.class)) {
                if (!(element.getItem() instanceof Artifact)) {
                    continue;
                }
                Artifact item = (Artifact) element.getItem();
                if (!item.getId().equals(payload.getItemId())) {
                    continue;
                }
                item.setSelected(payload.isSelected());
                item.setLocked(payload.isLocked());
                element.setSelected(payload.isSelected());
                element.setLocked(payload.isLocked());
            }
        });
        emptyTextElement.setValue(NewYearI18n.ARTIFACT_PAGE_EMPTY);
        setDeletionEnabled(true);
        setLockEnabled(true);
        setSortSettingsEnabled(true);
    }

    @Override
    protected SelectableItemElement<Artifact> createElement(Artifact artifact) {
        return new SelectableItemElement<Artifact>(this, artifact) {
            @Override
            public void setItem(Artifact item) {
                super.setItem(item);
                setSelected(item.isSelected());
                setLocked(item.isLocked());
            }
        };
    }

    @Override
    protected List<String> getFooterText() {
        return Arrays.asList(NewYearI18n.ARTIFACT_PAGE_EQUIP, NewYearI18n.ARTIFACT_PAGE_DELETE, NewYearI18n.ARTIFACT_PAGE_LOCK);
    }
}
