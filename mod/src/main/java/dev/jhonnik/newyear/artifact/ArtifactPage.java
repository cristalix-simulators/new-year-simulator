package dev.jhonnik.newyear.artifact;

import dev.jhonnik.newyear.NewYearTexture;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.Arrays;
import java.util.List;

public class ArtifactPage extends SelectablePage<Artifact> {

    public ArtifactPage(InventoryMenu menu) {
        super(menu, Artifact.SECTION, "Артефакты");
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
        emptyTextElement.setValue("Добывайте деревья и цветы, чтобы находить артефакты");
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
        return Arrays.asList("\uE3FE Надеть/Снять", "\uE3FF Удалить", "\uE3FE + CTRL Заблокировать");
    }
}
