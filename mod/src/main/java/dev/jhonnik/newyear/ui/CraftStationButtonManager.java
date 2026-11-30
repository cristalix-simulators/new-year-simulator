package dev.jhonnik.newyear.ui;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.xdark.clientapi.event.input.MousePress;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Keeps the craft station buttons of one craft and sends a click on the one the player looks at. The crafts share
 * all of this, they only have their own data, button, channel and click message.
 *
 * @param <D> the data of the button sent by the server
 * @param <B> the button
 */
public abstract class CraftStationButtonManager<D extends VisualObjectData, B extends CraftStationButton>
        implements VisualManager<D, B> {

    private static final long CLICK_COOLDOWN_MILLIS = 500;

    private final Map<UUID, B> buttons = new HashMap<>();
    private final String clickCooldownKey;
    private final String clickChannel;

    protected CraftStationButtonManager(String clickCooldownKey, String clickChannel) {
        this.clickCooldownKey = clickCooldownKey;
        this.clickChannel = clickChannel;
    }

    protected abstract B createButton(D data);

    protected abstract void applyData(B button, D data);

    protected abstract UUID idOf(D data);

    /**
     * The message the server gets when the player clicks the button.
     */
    protected abstract Object clickPayload(UUID buttonId);

    @Override
    @SuppressWarnings("unchecked")
    public void init() {
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) {
                return;
            }

            if (event.getState() || event.getButton() != 1) {
                return;
            }

            B button = (B) BoundingBoxUtil.getClosestVisibleElement(buttons.values());

            if (button == null || !button.isActive()) {
                return;
            }

            CooldownUtils.execute(
                    clickCooldownKey,
                    () -> MessageService.get().sendJson(clickChannel, clickPayload(button.getObjectId())),
                    CLICK_COOLDOWN_MILLIS,
                    TimeUnit.MILLISECONDS
            );
        });
    }

    @Override
    public B getVisualObject(UUID id) {
        return buttons.get(id);
    }

    @Override
    public void add(D data) {
        B button = createButton(data);

        update(button, data);
        buttons.put(idOf(data), button);

        WorldContext.add(button);
    }

    @Override
    public void remove(B button) {
        buttons.remove(button.getObjectId());
        WorldContext.remove(button);
    }

    @Override
    public void update(B button, D data) {
        applyData(button, data);
    }

}
