package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.V3;

import java.util.List;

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
    private final Button next = new Button(NewYearI18n.COMMON_CONTINUE)
            .setSize(new V3(248, 38)).setButtonColorInstant(NewYearMenuTheme.PRIMARY);
    private boolean showing;

    ToyMachineResultModal(Runnable onDismiss) {
        this.onDismiss = onDismiss;
        disableCloseAnimation();
        scroll.setDisableBarOnInactive(true);
        scroll.setPos(new V3(14, 14));
        content.addChild(background, scroll, next);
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

    void show(List<Toy> toys) {
        if (toys == null || toys.isEmpty()) {
            return;
        }
        int columns = Math.min(ToyMachineScene.COLUMNS, toys.size());
        boolean scrollable = toys.size() > ToyMachineScene.COLUMNS;
        double width = Math.max(340, Math.min(980, columns * 190 + 28 + (scrollable ? 14 : 0)));
        content.setSizeX(width);
        background.setSizeX(width);
        scroll.setSizeX(width - 28);
        scene.setSizeX(width - 28 - (scrollable ? 14 : 0));
        scene.showResults(toys);
        scroll.clearChildren();
        scroll.addChild(scene);
        next.setPos(new V3((width - 248) / 2, 384));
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
