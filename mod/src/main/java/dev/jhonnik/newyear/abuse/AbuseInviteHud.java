package dev.jhonnik.newyear.abuse;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.PostOverlay;
import gg.cristalix.enginex.util.TextUtil;

/**
 * Registration popup on the right side of the screen. The key registers for the arena of a running arena abuse and,
 * once registered, takes the player off the list again. The server confirms every change by sending the invite
 * again, so the card always shows what the server knows.
 */
public class AbuseInviteHud implements Bean {

    private static final double RIGHT_MARGIN = -16;

    private final String bindDescription;
    private final String registerHintKey;
    private final String unregisterHintKey;
    private final String registeredKey;
    private final String playersKey;

    private Container container;
    private AbuseInviteElement element;
    private String eventId;
    private boolean registered;
    private long endTime;
    private long totalMillis;

    /**
     * @param bindDescription   description of the bind that calls {@link #register()}
     * @param registerHintKey   i18n key of what the key does for a player who is not registered
     * @param unregisterHintKey i18n key of what the key does for a registered player
     * @param registeredKey     i18n key of the line a registered player sees
     * @param playersKey        i18n key of the registered and free places line, its arguments are the two numbers
     */
    public AbuseInviteHud(String bindDescription, String registerHintKey, String unregisterHintKey, String registeredKey,
                          String playersKey) {
        this.bindDescription = bindDescription;
        this.registerHintKey = registerHintKey;
        this.unregisterHintKey = unregisterHintKey;
        this.registeredKey = registeredKey;
        this.playersKey = playersKey;
    }

    @Override
    public void init() {
        container = new Container()
                .setSize(new V3(1, 1))
                .setOriginAndAlign(Relative.RIGHT)
                .setPos(new V3(RIGHT_MARGIN, 0));
        container.setSkipRenderWhenDebugInfoOpen(true);
        container.setSkipRenderWhenPlayerListOpen(true);

        MessageService.registerListener(AbuseInvitePayload.class, AbuseInvitePayload.CHANNEL, this::onInvite);
        Enginex.registerEvent(GameTickPre.class, event -> tick());
        Enginex.getMinecraft().execute(() -> PostOverlay.add(container));
    }

    private void onInvite(AbuseInvitePayload payload) {
        boolean sameInvite = payload.getEventId() != null && payload.getEventId().equals(eventId);
        boolean wasRegistered = registered && sameInvite;
        hide();
        if (payload.getRemainingMillis() <= 0 || payload.getEventId() == null) {
            return;
        }

        this.eventId = payload.getEventId();
        this.registered = payload.isRegistered();
        this.endTime = System.currentTimeMillis() + payload.getRemainingMillis();
        // The first invite of a registration tells its whole length, later ones only update the state.
        this.totalMillis = sameInvite ? Math.max(totalMillis, payload.getRemainingMillis()) : payload.getRemainingMillis();

        String hint = TextUtil.getLocalizedText(SimulatorI18n.of(registered ? unregisterHintKey : registerHintKey));
        String registeredText = TextUtil.getLocalizedText(SimulatorI18n.of(registeredKey));
        String playersText = TextUtil.getLocalizedText(SimulatorI18n.of(playersKey, payload.getRegisteredCount()));
        this.element = new AbuseInviteElement(
                payload.getTitle(), payload.getDescription(), registered, registeredText, playersText,
                KeyBind.getDisplayString(bindDescription), hint, payload.getRemainingMillis() / 1000.0, totalMillis / 1000.0,
                payload.getBanner());
        container.addChild(element);
        if (registered && !wasRegistered) {
            element.playRegisteredEffect();
        }
    }

    private void tick() {
        if (element == null) {
            return;
        }

        long left = endTime - System.currentTimeMillis();
        if (left <= 0) {
            hide();
            return;
        }
        element.setSecondsLeft((int) Math.ceil(left / 1000.0));
    }

    /**
     * Registers for the offered arena, or leaves the list when already registered. No-op when nothing is offered.
     */
    public void register() {
        if (element == null || eventId == null) {
            return;
        }

        MessageService.get().sendJson(AbuseRegisterPayload.CHANNEL, new AbuseRegisterPayload(eventId, !registered));
    }

    private void hide() {
        if (element != null) {
            container.removeChild(element);
        }
        element = null;
        eventId = null;
    }

}
