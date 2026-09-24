package dev.jhonnik.newyear.wrappingpaper.button;

import dev.jhonnik.newyear.NewYearChannel;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.input.MousePress;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class WrappingPaperCraftButtonManager implements
        VisualManager<WrappingPaperCraftButtonData, WrappingPaperCraftButton> {

    private final Map<UUID, WrappingPaperCraftButton> buttons = new HashMap<>();

    @Override
    public void init() {
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) return;
            if (event.getState()) return;
            if (event.getButton() != 1) return;

            WrappingPaperCraftButton button =
                    (WrappingPaperCraftButton) BoundingBoxUtil.getClosestVisibleElement(buttons.values());

            if (button == null || !button.isActive()) {
                return;
            }

            CooldownUtils.execute(
                    "wrapping-paper-craft-button-click",
                    () -> MessageService.get().sendJson(
                            NewYearChannel.CLICK_WRAPPING_PAPER_CRAFT_BUTTON,
                            new ClickWrappingPaperCraftButtonPayload(
                                    button.getObjectId()
                            )
                    ),
                    500,
                    TimeUnit.MILLISECONDS
            );
        });
    }

    @Override
    public String getType() {
        return WrappingPaperCraftButtonData.TYPE;
    }

    @Override
    public WrappingPaperCraftButton getVisualObject(UUID id) {
        return buttons.get(id);
    }

    @Override
    public void add(WrappingPaperCraftButtonData data) {
        WrappingPaperCraftButton button = new WrappingPaperCraftButton(data.getId());

        update(button, data);
        buttons.put(data.getId(), button);

        WorldContext.add(button);
    }

    @Override
    public void remove(WrappingPaperCraftButton button) {
        buttons.remove(button.getObjectId());
        WorldContext.remove(button);
    }

    @Override
    public void update(WrappingPaperCraftButton button, WrappingPaperCraftButtonData data) {
        button.applyData(data);
    }
}