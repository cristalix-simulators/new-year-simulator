package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.tutorial.TutorialService;
import dev.matswuuu.simulator.tutorial.handler.TutorialHintHandler;
import dev.matswuuu.simulator.tutorial.hint.WorldHintData;
import dev.matswuuu.simulator.tutorial.hint.WorldHintElement;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.transfer.ModTransfer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ToyMachineHintHandler implements Bean, TutorialHintHandler<WorldHintData> {

    public static final String ID = "toy-machine";

    private final TutorialService tutorialService;
    private final Map<WorldHintData, WorldHintElement> hints = new HashMap<>();
    private final Map<WorldHintData, UUID> arrows = new HashMap<>();

    public ToyMachineHintHandler(TutorialService tutorialService) {
        this.tutorialService = tutorialService;
    }

    @Override
    public void init() {
        tutorialService.registerHintHandler(ID, this);
    }

    @Override
    public void showHint(WorldHintData data) {
        removeHint(data);
        V3 location = MessageUtils.from(data.getPos());
        V3 size = MessageUtils.from(data.getSize());
        V3 rotation = MessageUtils.from(data.getRotation());
        Container machine = new Container()
                .setPos(location)
                .setSize(size)
                .setRenderSize(VisualUtils.rotateSize(size.multiply(16), rotation))
                .setOrigin(MessageUtils.from(data.getOrigin()))
                .setAlign(MessageUtils.from(data.getAlign()))
                .setRotation(rotation)
                .setInteractive(false);

        WorldHintElement hint = new WorldHintElement(ID);
        hint.setTargetElement(machine);
        addLeftLabel(hint, data.getText());
        hint.start();
        hints.put(data, hint);
        if (data.isShowPathArrow()) {
            UUID id = UUID.randomUUID();
            ModTransfer transfer = new ModTransfer().writeByte(1).writeUUID(id)
                    .writeColor(AbstractMenu.TUTORIAL_HINT).writeBoolean(true).writeV3(location);
            MessageService.get().sendToMod("w4:p15r:show", transfer.getBuffer());
            arrows.put(data, id);
        }
    }

    private static void addLeftLabel(WorldHintElement hint, String value) {
        Text label = new Text()
                .setValue(UIHintElement.formatText(value, AbstractMenu.TUTORIAL_HINT))
                .setShadow(true)
                .setScale(0.16)
                .setOrigin(new V3(1, 0.5, 0.5));
        hint.addChild(label);
        VisualUtils.registerRotation(label);

        hint.registerEvent(PreTransformEvent.class, event -> {
            V3 size = hint.getSize();
            V3 origin = hint.getOrigin();
            V3 center = new V3(size.getX() * (2 * origin.getX() - 0.5),
                    size.getY() * (2 * origin.getY() - 0.5), size.getZ() / 2);
            V3 leftOffset = VisualUtils.getCameraRightOffset(size.multiply(1.15), 2).multiply(-1);
            label.setPos(center.add(leftOffset));
            label.setClientAutoSkip(Math.max(size.getX(), size.getZ()) / label.getScale().getX());
        });
    }

    @Override
    public void removeHint(WorldHintData data) {
        WorldHintElement hint = hints.remove(data);
        if (hint != null) {
            hint.remove();
        }
        UUID arrow = arrows.remove(data);
        if (arrow != null) {
            ModTransfer transfer = new ModTransfer().writeByte(1).writeUUID(arrow);
            MessageService.get().sendToMod("w4:p15r:remove", transfer.getBuffer());
        }
    }

    @Override
    public void destroy() {
        for (WorldHintData data : new ArrayList<>(hints.keySet())) {
            removeHint(data);
        }
    }
}
