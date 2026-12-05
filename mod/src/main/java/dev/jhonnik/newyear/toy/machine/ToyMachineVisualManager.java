package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.input.Mouse;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ToyMachineVisualManager implements VisualManager<ToyMachineVisualData, ToyMachineVisual> {

    private final Map<UUID, ToyMachineVisual> machines = new HashMap<>();
    private final ToyMachineHoverInfo hoverInfo = new ToyMachineHoverInfo();

    private boolean rightButtonWasDown;

    public ToyMachineVisualManager(TopHudVisibility topHudVisibility) {
        hoverInfo.setShownListener(shown -> topHudVisibility.setBlocked(TopHudBlocker.TOY_MACHINE_HOVER, shown));
    }

    @Override
    public void init() {
        hoverInfo.register();

        Enginex.registerEvent(
                GameTickPre.class,
                event -> updateInteraction()
        );
    }

    @Override
    public String getType() {
        return ToyMachineVisualData.TYPE;
    }

    @Override
    public ToyMachineVisual getVisualObject(UUID id) {
        return machines.get(id);
    }

    @Override
    public void add(ToyMachineVisualData data) {
        ToyMachineVisual machine = new ToyMachineVisual(data);

        machines.put(data.getId(), machine);
        WorldContext.add(machine);
    }

    @Override
    public void remove(ToyMachineVisual machine) {
        machines.remove(machine.getObjectId());
        WorldContext.remove(machine);
    }

    @Override
    public void update(ToyMachineVisual machine, ToyMachineVisualData data) {
        machine.applyData(data);
    }

    private void updateInteraction() {
        boolean rightButtonDown = Mouse.isButtonDown(1);

        if (Enginex.getScreen() != null) {
            hoverInfo.setShown(false);
            rightButtonWasDown = rightButtonDown;
            return;
        }

        ToyMachineVisual machine = getHoveredMachine();

        if (machine == null) {
            hoverInfo.setShown(false);
        } else {
            hoverInfo.update(machine.getData());
            hoverInfo.setShown(true);
        }

        if (rightButtonDown && !rightButtonWasDown && machine != null) {
            ToyMachineVisualData data = machine.getData();

            if (data.isPurchaseRequired()) {
                hoverInfo.setShown(false);

                new ToyMachinePurchaseMenu().openPurchase(data.getDonateProductId()
                );
            } else {
                MessageService.get().sendJson(
                        ToyMachineUsePayload.CHANNEL,
                        new ToyMachineUsePayload(machine.getObjectId())
                );
            }
        }

        rightButtonWasDown = rightButtonDown;
    }

    private ToyMachineVisual getHoveredMachine() {
        return (ToyMachineVisual) BoundingBoxUtil.getClosestVisibleElement(machines.values());
    }
}
