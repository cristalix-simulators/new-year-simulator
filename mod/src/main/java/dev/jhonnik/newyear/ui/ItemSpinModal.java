package dev.jhonnik.newyear.ui;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.screen.type.GuiModal;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

@Getter
public class ItemSpinModal extends AbstractModal {

    private static final double SPIN_SIZE = 630;
    private static final double DISPLAY_SIZE = 330;

    private final Container content = new Container()
            .setOriginAndAlign(Relative.CENTER)
            .setInteractive(false);

    private final Text title = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(2)
            .setOriginAndAlign(Relative.CENTER)
            .setPos(new V3(0, -SPIN_SIZE / 2 - 20));

    private final ItemSpinElement spin = new ItemSpinElement(SPIN_SIZE, DISPLAY_SIZE)
            .setOriginAndAlign(Relative.CENTER);

    private final Text name = new Text()
            .setScale(1.55)
            .setOriginAndAlign(Relative.CENTER)
            .setPos(new V3(0, SPIN_SIZE / 2 + 10));

    private final Button continueButton = new Button()
            .setButtonColor(AbstractMenu.PRIMARY_BUTTON)
            .setText(NewYearI18n.COMMON_CONTINUE)
            .setSize(new V3(240, 38))
            .setOriginAndAlign(Relative.CENTER)
            .setPos(new V3(0, SPIN_SIZE / 2 + 72));

    private Runnable onDismiss;

    public ItemSpinModal() {
        content.addChild(title, spin, name, continueButton);
        addChild(content);

        continueButton.registerEvent(ButtonLeftActionEvent.class, event -> close());
    }

    public ItemSpinModal setOnDismiss(Runnable onDismiss) {
        this.onDismiss = onDismiss;
        return this;
    }

    public void show(GameObject object) {
        show("", object);
    }

    public void show(String titleValue, GameObject object) {
        title.setValue(titleValue == null ? "" : titleValue);
        title.setEnabled(!title.getValue().isEmpty());

        spin.getDisplay().reset();
        spin.apply(object);

        name.setValue(object == null ? "" : SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, object.getDisplayNameColor(), object.getDisplayName()));

        Color rarityColor = object instanceof HasRarity
                ? HasRarityElement.fromRarity(((HasRarity) object).getRarity())
                : null;
        spin.getSpinImage().setColor(rarityColor == null ? Palette.WHITE.clone() : rarityColor.clone());

        open();
    }

    @Override
    public void open() {
        if (getScreen() != null) {
            setSize(getScreen().getSize());
        }
        super.open();
    }

    @Override
    public void close() {
        boolean wasActive = isActive();
        super.close();
        if (wasActive && onDismiss != null) {
            onDismiss.run();
        }
    }

    @Override
    public GuiModal setSize(V3 size) {
        super.setSize(size);
        if (content != null) {
            content.setSize(size);
        }
        return this;
    }

}
