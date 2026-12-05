package dev.jhonnik.newyear.abuse;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.settings.KeyBinding;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.PostOverlay;
import gg.cristalix.enginex.util.TextUtil;
import org.lwjgl.input.Keyboard;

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
     */
    public AbuseInviteHud(String bindDescription, String registerHintKey, String unregisterHintKey) {
        this.bindDescription = bindDescription;
        this.registerHintKey = registerHintKey;
        this.unregisterHintKey = unregisterHintKey;
    }

    @Override
    public void init() {
        container = new Container()
                .setSize(new V3(1, 1))
                .setOriginAndAlign(Relative.RIGHT)
                .setPos(new V3(RIGHT_MARGIN, 0));
        container.setSkipRenderWhenDebugInfoOpen(true);
        container.setSkipRenderWhenPlayerListOpen(true);
        container.registerEvent(SocialsUpdateStateEvent.class,
                event -> container.setPosX(event.isMenuOpened() ? event.getOffset() : RIGHT_MARGIN));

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
        this.element = new AbuseInviteElement(
                payload.getTitle(), payload.getDescription(), registered, payload.getRegisteredCount(),
                keyName(), hint, payload.getRemainingMillis() / 1000.0,
                totalMillis / 1000.0, payload.getBanner(), this::register);
        container.addChild(element);
        if (registered && !wasRegistered) {
            element.playRegisteredEffect();
        }
    }

    /**
     * The plain name of the bound key: the client would give a picture of the key instead.
     */
    private String keyName() {
        KeyBinding binding = Enginex.getClientApi().settingsManager().getBindingByName(bindDescription);
        if (binding == null) {
            return "?";
        }
        int code = binding.getKeyCode();
        // Mouse buttons are bound with negative codes.
        return code < 0 ? "M" + (code + 101) : Keyboard.getKeyName(code);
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
