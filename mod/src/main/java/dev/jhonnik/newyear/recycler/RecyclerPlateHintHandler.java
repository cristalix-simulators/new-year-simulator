package dev.jhonnik.newyear.recycler;

import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.tutorial.TutorialService;
import dev.matswuuu.simulator.tutorial.handler.TutorialHintHandler;
import dev.matswuuu.simulator.tutorial.hint.WorldHintData;
import dev.matswuuu.simulator.tutorial.hint.WorldHintElement;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.math.V3;

import java.util.HashMap;
import java.util.Map;

public final class RecyclerPlateHintHandler implements Bean, TutorialHintHandler<WorldHintData> {

    public static final String ID = "recycler-plate";

    private final TutorialService tutorialService;
    private final Map<WorldHintData, WorldHintElement> hints = new HashMap<>();

    public RecyclerPlateHintHandler(TutorialService tutorialService) {
        this.tutorialService = tutorialService;
    }

    @Override
    public void init() {
        tutorialService.registerHintHandler(ID, this);
    }

    @Override
    public void showHint(WorldHintData data) {
        removeHint(data);

        V3 size = MessageUtils.from(data.getSize());
        V3 rotation = MessageUtils.from(data.getRotation());
        Container plate = new Container()
                .setPos(MessageUtils.from(data.getPos()))
                .setSize(size)
                .setRenderSize(VisualUtils.rotateSize(size.multiply(16), rotation))
                .setOrigin(MessageUtils.from(data.getOrigin()))
                .setAlign(MessageUtils.from(data.getAlign()))
                .setRotation(rotation)
                .setInteractive(false);

        WorldHintElement hint = new WorldHintElement(ID);
        hint.setTargetElement(plate);
        hint.setText(data.getText());
        hint.start();
        hints.put(data, hint);
    }

    @Override
    public void removeHint(WorldHintData data) {
        WorldHintElement hint = hints.remove(data);
        if (hint != null) {
            hint.remove();
        }
    }

    @Override
    public void destroy() {
        hints.values().forEach(WorldHintElement::remove);
        hints.clear();
    }
}
