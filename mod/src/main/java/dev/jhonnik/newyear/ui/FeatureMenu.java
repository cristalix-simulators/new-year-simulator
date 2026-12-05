package dev.jhonnik.newyear.ui;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.LoadingContainer;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.V3;

public final class FeatureMenu extends AbstractMenu {
    private final String title;
    private Runnable onOpen = () -> {};

    public FeatureMenu(String title) {
        this.title = title;
    }

    public void setContent(LoadingContainer content) {
        content.setPos(new V3(14, 14));
        CarvedRectangle panel = new CarvedRectangle()
                .setSize(new V3(content.getSizeX() + 28, content.getSizeY() + 28))
                .setCarveSize(4)
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(content);

        getRootElement().addChild(panel);
        setHeader(title);
    }

    /**
     * Shows the content right over the world under the header, without the shared plate.
     */
    public void setFloatingContent(LoadingContainer content) {
        getRootElement().addChild(content);
        setHeader(title);
    }

    public void setOnOpen(Runnable onOpen) {
        this.onOpen = onOpen;
    }

    @Override
    public void open() {
        super.open();
        onOpen.run();
    }
}
