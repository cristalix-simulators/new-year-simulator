package dev.jhonnik.newyear.gift.craft.button;

import dev.jhonnik.newyear.NewYearChannel;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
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

public class GiftCraftButtonManager implements VisualManager<GiftCraftButtonData, GiftCraftButton>, Bean {

    private final Map<UUID, GiftCraftButton> buttons = new HashMap<>();

    @Override
    public void init() {
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) {
                return;
            }

            if (event.getState() || event.getButton() != 1) {
                return;
            }

            GiftCraftButton button = (GiftCraftButton) BoundingBoxUtil.getClosestVisibleElement(buttons.values());

            if (button == null || !button.isActive()) {
                return;
            }

            CooldownUtils.execute(
                    "gift-craft-button-click",
                    () -> MessageService.get().sendJson(
                            NewYearChannel.CLICK_GIFT_CRAFT_BUTTON,
                            new ClickGiftCraftButtonPayload(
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
        return GiftCraftButtonData.TYPE;
    }

    @Override
    public GiftCraftButton getVisualObject(UUID id) {
        return buttons.get(id);
    }

    @Override
    public void add(GiftCraftButtonData data) {
        GiftCraftButton button = new GiftCraftButton(data.getId());

        update(button, data);
        buttons.put(data.getId(), button);

        WorldContext.add(button);
    }

    @Override
    public void remove(GiftCraftButton button) {
        buttons.remove(button.getObjectId());
        WorldContext.remove(button);
    }

    @Override
    public void update(GiftCraftButton button, GiftCraftButtonData data) {
        button.applyData(data);
    }
}