package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.element.Wrapper;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.Relative;

import java.util.List;
import java.util.Set;

final class ToyMachineResultModal extends AbstractModal {

    private final Runnable onDismiss;
    private final Container content = new Container().setSize(new V3(340, 436));
    private final CarvedRectangle background = new CarvedRectangle()
            .setSize(new V3(340, 436)).setCarveSize(2)
            .setColor(NewYearMenuTheme.PANEL)
            .setOutlineColor(NewYearMenuTheme.BORDER).setInteractive(false);
    private static final double VIEWPORT_HEIGHT =
            ToyMachineScene.TOP + ToyMachineScene.ROW_HEIGHT + ToyMachineScene.BOTTOM;
    private final ToyMachineScene scene = new ToyMachineScene(312);
    private final VerticalScrollView<VerticalLayout> scroll =
            new VerticalScrollView<>(VerticalLayout.class)
                    .setSize(new V3(312, VIEWPORT_HEIGHT));
    private final Wrapper scrollWrapper = new Wrapper(scroll);
    private final Button next = new Button(NewYearI18n.COMMON_CONTINUE)
            .setSize(new V3(248, 38)).setButtonColorInstant(NewYearMenuTheme.PRIMARY);
    private final Text skipped = new Text().setOriginAndAlign(Relative.TOP)
            .setScale(0.85).setInteractive(false);
    private boolean showing;

    ToyMachineResultModal(Runnable onDismiss) {
        this.onDismiss = onDismiss;
        disableCloseAnimation();
        scroll.setDisableBarOnInactive(true);
        scrollWrapper.setPos(new V3(14, 14));
        content.addChild(background, scrollWrapper, skipped, next);
        root.addChild(content);
        setHeader(NewYearI18n.TOY_TOY_MACHINE_RESULT_MODAL_YOUR_TOYS);
        next.getTextElement().setScale(1.1);
        next.registerEvent(ButtonLeftActionEvent.class, event -> close());
        root.registerEvent(PreRenderEvent.class, event -> {
            if (showing) {
                scene.tick();
            }
        });
    }

    void show(List<Toy> toys, Set<String> bannedNames, int skippedCount) {
        boolean hasToys = !toys.isEmpty();
        int columns = Math.min(ToyMachineScene.COLUMNS, toys.size());
        boolean scrollable = toys.size() > ToyMachineScene.COLUMNS;
        double width = Math.max(340, Math.min(980, columns * 190 + 28 + (scrollable ? 14 : 0)));
        content.setSizeX(width);
        background.setSizeX(width);
        double scrollbarWidth = scroll.getBar().getPosX() + scroll.getBar().getSizeX();
        scroll.setSizeX(width - 28 - (scrollable ? scrollbarWidth : 0));
        scrollWrapper.setSizeX(width - 28);
        scene.setSizeX(scroll.getSizeX());
        scrollWrapper.setEnabled(hasToys);
        double height = hasToys ? 436 : 110;
        content.setSizeY(height);
        background.setSizeY(height);
        skipped.setEnabled(skippedCount > 0);
        skipped.setValue(SimulatorI18n.of(NewYearI18n.TOY_MACHINE_SKIPPED_TOYS, skippedCount));
        skipped.setPosY(hasToys ? 360 : 22);
        scroll.clearChildren();
        if (hasToys) {
            scene.showResults(toys, bannedNames);
            scroll.addChild(scene);
        }
        next.setPos(new V3((width - 248) / 2, height - 52));
        header.setSizeX(width);
        showing = true;
        open();
    }

    void hide() {
        showing = false;
        scene.reset();
        super.closeInstant();
    }

    @Override
    public void close() {
        if (!showing) {
            return;
        }
        showing = false;
        scene.reset();
        super.close();
        onDismiss.run();
    }
}
