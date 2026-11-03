package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.attack.FlowerAttackPayload;
import dev.jhonnik.newyear.flower.attack.FlowerAttackStatePayload;
import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.jhonnik.newyear.tool.ToolCooldownBar;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.input.Mouse;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class FlowerVisualManager implements VisualManager<FlowerVisualData, FlowerVisual> {

    private final Map<UUID, FlowerVisual> flowers = new HashMap<>();
    private final FlowerHoverInfo hoverInfo = new FlowerHoverInfo();

    private UUID attackingFlowerId;
    private final ToolCooldownBar cooldownBar = new ToolCooldownBar(true);

    private final TopHudVisibility topHudVisibility;

    public FlowerVisualManager(TopHudVisibility topHudVisibility) {
        this.topHudVisibility = topHudVisibility;
    }

    @Override
    public void init() {
        Overlay.add(hoverInfo);
        Overlay.add(cooldownBar);

        Enginex.registerEvent(
                GameTickPre.class,
                event -> {
                    updateAttackInput();
                    cooldownBar.updateVisibility(hoverInfo.isEnabled());
                }
        );

        MessageService.registerListener(
                FlowerAttackStatePayload.class,
                FlowerAttackStatePayload.CHANNEL,
                this::handleAttackState
        );
    }

    @Override
    public String getType() {
        return FlowerVisualData.TYPE;
    }

    @Override
    public FlowerVisual getVisualObject(UUID id) {
        return flowers.get(id);
    }

    @Override
    public void add(FlowerVisualData data) {
        FlowerVisual flower = new FlowerVisual(data);

        flowers.put(data.getId(), flower);
        WorldContext.add(flower);
    }

    @Override
    public void remove(FlowerVisual flower) {
        UUID flowerId = flower.getObjectId();

        if (Objects.equals(attackingFlowerId, flowerId)) {
            attackingFlowerId = null;
        }

        flowers.remove(flowerId);
        WorldContext.remove(flower);
    }

    @Override
    public void update(FlowerVisual flower, FlowerVisualData data) {
        flower.applyData(data);
    }

    public FlowerVisual getHoveredFlower() {
        return (FlowerVisual) BoundingBoxUtil.getClosestVisibleElement(flowers.values());
    }

    private void handleAttackState(FlowerAttackStatePayload payload) {
        cooldownBar.updateState(payload.getTotalCooldownMillis(), payload.getRemainingCooldownMillis());
        FlowerVisual flower = flowers.get(payload.getFlowerId());

        if (flower == null) {
            return;
        }

        if (payload.isAttacking() && !Objects.equals(attackingFlowerId, payload.getFlowerId())) {
            return;
        }

        flower.applyAttackState(payload);

        if (!payload.isAttacking() && Objects.equals(attackingFlowerId, payload.getFlowerId())) {
            attackingFlowerId = null;
        }
    }

    private void updateAttackInput() {
        if (Enginex.getScreen() != null) {
            hideHoverInfo();
            stopAttack();
            return;
        }

        FlowerVisual hoveredFlower = getHoveredFlower();

        if (hoveredFlower == null) {
            hideHoverInfo();
            stopAttack();
            return;
        }

        if (!hoveredFlower.isWithinAttackDistance()) {
            hideHoverInfo();
            stopAttack();
            return;
        }

        UUID hoveredFlowerId = hoveredFlower.getObjectId();
        boolean rightButtonDown = Mouse.isButtonDown(1);
        boolean attacking = Objects.equals(attackingFlowerId, hoveredFlowerId);

        hoverInfo.update(hoveredFlower.getData(), rightButtonDown && attacking);

        hoverInfo.setEnabled(true);
        topHudVisibility.setBlocked(TopHudBlocker.FLOWER_HOVER, true);

        if (!rightButtonDown) {
            stopAttack();
            return;
        }

        if (attacking) {
            return;
        }

        stopAttack();
        startAttack(hoveredFlowerId);

        hoverInfo.update(hoveredFlower.getData(), true);
    }

    private void hideHoverInfo() {
        hoverInfo.setEnabled(false);
        topHudVisibility.setBlocked(TopHudBlocker.FLOWER_HOVER, false);
    }

    private void startAttack(UUID flowerId) {
        attackingFlowerId = flowerId;

        MessageService.get().sendJson(
                FlowerAttackPayload.CHANNEL,
                new FlowerAttackPayload(flowerId, true)
        );
    }

    private void stopAttack() {
        if (attackingFlowerId == null) {
            return;
        }

        UUID flowerId = attackingFlowerId;
        attackingFlowerId = null;

        MessageService.get().sendJson(
                FlowerAttackPayload.CHANNEL,
                new FlowerAttackPayload(flowerId, false)
        );
    }
}
