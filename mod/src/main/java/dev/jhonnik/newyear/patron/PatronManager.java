package dev.jhonnik.newyear.patron;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class PatronManager implements Bean {
    private static final long RETRY_NANOS = 5_000_000_000L;
    private static final double INTERACTION_DISTANCE_SQUARED = 36;

    private final PatronMenu menu = new PatronMenu(this);
    private final HoverInfo hoverInfo = new HoverInfo();

    private final List<PodiumView> podiumModels = new ArrayList<>();

    private PatronPayload.State state;
    private PatronPayload.Podiums podiums;
    private PatronPayload.Request pending;

    private long sentAt;
    private World world;

    private boolean active;
    private boolean rollAfterRefresh;
    private boolean previousRightDown;

    @Override
    public void init() {
        active = true;
        previousRightDown = Mouse.isButtonDown(1);

        Overlay.add(hoverInfo);

        MessageService.registerListener(PatronPayload.State.class, PatronPayload.STATE_CHANNEL, payload -> Enginex.getMinecraft().execute(() -> acceptState(payload)));
        MessageService.registerListener(PatronPayload.Podiums.class, PatronPayload.PODIUM_CHANNEL, payload -> Enginex.getMinecraft().execute(() -> acceptPodiums(payload)));
        Enginex.registerEvent(GameTickPre.class, event -> tick());
    }

    public void request(PatronPayload.Action action, int slot, String patronId) {
        if (!active || state == null || pending != null) {
            return;
        }

        PatronPayload.Request request = new PatronPayload.Request();
        request.setRequestId(UUID.randomUUID());
        request.setSessionId(state.getSessionId());
        request.setRevision(state.getRevision());
        request.setAction(action);
        request.setSlot(slot);
        request.setPatronId(patronId);

        pending = request;
        menu.setPending(true);
        sendPending();
    }

    private void sendPending() {
        if (pending == null) {
            return;
        }

        sentAt = System.nanoTime();

        try {
            MessageService.get().sendJson(PatronPayload.REQUEST_CHANNEL, pending);
        } catch (RuntimeException exception) {
            if (pending.getAction() == PatronPayload.Action.OPEN_PODIUM) {
                hoverInfo.showError("Не удалось отправить запрос");
            } else {
                menu.showStatus("Не удалось отправить запрос. Повторяем...");
            }
            LoggerUtils.error("Failed to send patron request. requestId=" + pending.getRequestId(), exception);
        }
    }

    private void acceptState(PatronPayload.State payload) {
        if (!active || payload == null) {
            return;
        }

        checkWorld();

        if (Enginex.getMinecraft().getPlayer() == null) {
            return;
        }

        if (!payload.isOpenMenu()) {
            if (pending == null || !pending.getRequestId().equals(payload.getRequestId())) {
                return;
            }
        }

        boolean openingPodium = pending != null && pending.getAction() == PatronPayload.Action.OPEN_PODIUM;
        boolean hasError = payload.getError() != null && !payload.getError().isEmpty();
        boolean shouldRoll = rollAfterRefresh && !payload.isOpenMenu() && pending != null && pending.getAction() == PatronPayload.Action.REFRESH && !hasError;

        rollAfterRefresh = false;
        pending = null;
        state = payload;

        menu.apply(payload);

        if (payload.isOpenMenu() && payload.getPreviewId() != null && payload.getSelectedSlot() != null) {
            menu.focusPatron(payload.getPreviewId(), payload.getSelectedSlot());
        }

        if (openingPodium && hasError) {
            hoverInfo.showError(payload.getError());
        }

        if (payload.isOpenMenu()) {
            clearHover();
            menu.open();
        }

        if (shouldRoll && Enginex.getCurrentScreen() == menu) {
            request(PatronPayload.Action.ROLL, 0, null);
        }
    }

    private void tick() {
        if (!active) {
            return;
        }

        checkWorld();

        boolean rightDown = Mouse.isButtonDown(1);
        boolean pressed = rightDown && !previousRightDown;

        previousRightDown = rightDown;

        if (Enginex.getMinecraft().getPlayer() == null) {
            pending = null;
            state = null;
            clearHover();
            return;
        }

        PodiumView target = findInteractionTarget();

        for (PodiumView view : podiumModels) {
            view.hovered = view == target;
        }

        if (target == null) {
            hoverInfo.setEnabled(false);
        } else {
            hoverInfo.update(target.data, pending != null);
            hoverInfo.setEnabled(true);

            if (pressed) {
                openPodium(target);
            }
        }

        if (pending != null && System.nanoTime() - sentAt >= RETRY_NANOS) {
            sendPending();
        }
    }

    private void checkWorld() {
        World current = Enginex.getMinecraft().getWorld();

        if (world == current) {
            return;
        }

        clearPodiums();

        podiums = null;
        pending = null;
        state = null;
        rollAfterRefresh = false;

        previousRightDown = Mouse.isButtonDown(1);

        menu.resetState();

        if (Enginex.getCurrentScreen() == menu) {
            menu.close();
        }

        world = current;
    }

    private void acceptPodiums(PatronPayload.Podiums payload) {
        if (!active || payload == null) {
            return;
        }

        checkWorld();

        if (world == null || Objects.equals(podiums, payload)) {
            return;
        }

        clearPodiums();
        podiums = payload;

        for (PatronPayload.Podium podium : payload.getPodiums()) {
            ModelDisplay display = podium.getDisplay();

            if (display == null || !display.isValid()) {
                continue;
            }

            PodiumView view = new PodiumView(podium);

            podiumModels.add(view);
            WorldContext.add(view);
        }
    }

    private PodiumView findInteractionTarget() {
        if (!active || Enginex.getScreen() != null || Enginex.getCurrentScreen() != null || Enginex.getMinecraft().getPlayer() == null || world == null) {
            return null;
        }

        PodiumView hovered = (PodiumView) BoundingBoxUtil.getClosestVisibleElement(podiumModels);

        if (hovered == null) {
            return null;
        }

        double dx = Enginex.getMinecraft().getPlayer().getX() - hovered.data.getX();
        double dy = Enginex.getMinecraft().getPlayer().getY() - hovered.data.getY();
        double dz = Enginex.getMinecraft().getPlayer().getZ() - hovered.data.getZ();

        return dx * dx + dy * dy + dz * dz <= INTERACTION_DISTANCE_SQUARED ? hovered : null;
    }

    public boolean hasInteractionTarget() {
        return findInteractionTarget() != null;
    }

    public boolean tryInteract() {
        PodiumView target = findInteractionTarget();

        if (target == null) {
            return false;
        }

        openPodium(target);
        return true;
    }

    private void openPodium(PodiumView target) {
        if (pending != null) {
            return;
        }

        PatronPayload.Request request = new PatronPayload.Request();
        request.setRequestId(UUID.randomUUID());
        request.setAction(PatronPayload.Action.OPEN_PODIUM);
        request.setSlot(target.data.getSlot());
        request.setPatronId(target.data.getPatronId());

        pending = request;
        sendPending();
    }

    private void clearHover() {
        hoverInfo.setEnabled(false);

        for (PodiumView view : podiumModels) {
            view.hovered = false;
        }
    }

    private void clearPodiums() {
        clearHover();

        for (PodiumView view : podiumModels) {
            WorldContext.remove(view);

            if (view.model.getModel() != null) {
                view.model.getModel().resetContext(view.model.getRenderId());
            }
        }

        podiumModels.clear();
    }

    public void rollAfterPurchase() {
        Enginex.getMinecraft().execute(() -> {
            if (!active || state == null || pending != null || Enginex.getCurrentScreen() != menu) {
                return;
            }

            rollAfterRefresh = true;
            request(PatronPayload.Action.REFRESH, 0, null);
        });
    }

    @Override
    public void destroy() {
        active = false;
        rollAfterRefresh = false;

        pending = null;
        state = null;
        podiums = null;
        world = null;

        clearPodiums();
        Overlay.remove(hoverInfo);
        menu.resetState();
    }

    private static Color rarityColor(String value) {
        for (Rarity rarity : Rarity.values()) {
            if (rarity.getColoredDisplayName().equals(value)) {
                Color color = HasRarityElement.fromRarity(rarity);

                return color == null ? new Color("#C8D5E5") : color.clone();
            }
        }

        return new Color("#C8D5E5");
    }

    private static final class HoverInfo extends VerticalLayout {
        private final Text name = new Text().setFont(Font.MINECRAFT_FIVE).setScale(1.05).setClientAutoSkip(280 / 1.05);
        private final Text rarity = new Text().setScale(0.9);
        private final Text slot = new Text().setScale(0.85).setColor(Palette.WHITE);
        private final Text bonuses = new Text().setScale(0.95).setClientAutoSkip(280 / 0.95);
        private final Text action = new Text().setScale(0.9);

        private PatronPayload.Podium shown;
        private String error;
        private long errorExpiresAt;

        private HoverInfo() {
            setInset(12);
            setSpacing(7);
            setColor(Palette.BLACK_62);
            setCarveSize(2);

            setOriginAndAlign(Relative.RIGHT);
            setPos(new V3(-18, 0));

            setInteractive(false);
            setSkipRenderWhenPlayerListOpen(true);
            setSkipRenderWhenDebugInfoOpen(true);
            setEnabled(false);

            addChild(name, rarity, slot, bonuses, action);
        }

        private void update(PatronPayload.Podium data, boolean pending) {
            boolean changed = !Objects.equals(shown, data);

            if (changed) {
                shown = data;
                error = null;
                errorExpiresAt = 0;

                name.setValue(data.getDisplayName() == null ? "Покровитель" : data.getDisplayName());
                name.setColor(rarityColor(data.getRarity()));
                rarity.setValue(data.getRarity() == null ? "" : data.getRarity());
                slot.setValue("§7Установлен в слоте §f" + (data.getSlot() + 1));
                bonuses.setValue(data.getStats() == null || data.getStats().isEmpty() ? "§7Нет бонусов" : String.join("\n", data.getStats()));
            }

            if (error != null && System.nanoTime() < errorExpiresAt) {
                action.setValue("§c" + error);
                action.setClientAutoSkip(280 / 0.9);
            } else {
                error = null;
                action.setValue(pending ? "§7Открываем..." : "§fПКМ §7Предпросмотр и управление");
                action.setClientAutoSkip(280 / 0.9);
            }
        }

        private void showError(String message) {
            error = message;
            errorExpiresAt = System.nanoTime() + 3_000_000_000L;
        }
    }

    private static final class PodiumView extends AbstractElement<PodiumView> {
        private final PatronPayload.Podium data;
        private final WorldBedrockModel model;

        private boolean hovered;
        private double hoverProgress;
        private long lastFrameAt;

        private PodiumView(PatronPayload.Podium data) {
            this.data = data;

            ModelDisplay display = data.getDisplay();

            setOrigin(new V3(0.5, 0, 0.5));
            setPos(new V3(data.getX(), data.getY(), data.getZ()));

            setSize(new V3(2, 2.6, 2));
            setRenderSize(new V3(32, 41.6, 32));

            setInteractive(true);
            setWorldRenderDistance(96);
            setEnableFrustumCulling(false);

            model = new WorldBedrockModel(display.getPath()) {
                @Override
                public String getForceTexture() {
                    return display.getTexturePath();
                }
            };

            model.setAlign(new V3(0.5, 0, 0.5));
            model.setRotation(new V3(0, data.getYaw(), 0));
            model.setScale(display.getScale());
            model.setAnimation(display.getAnimation());

            model.setInteractive(false);
            model.setWorldRenderDistance(96);
            model.setEnableFrustumCulling(false);

            addChild(model);

            registerEvent(PreTransformEvent.class, event -> animateHover());
        }

        private void animateHover() {
            long now = System.nanoTime();

            double delta = lastFrameAt == 0 ? 0 : Math.min(0.1, (now - lastFrameAt) / 1_000_000_000.0);
            lastFrameAt = now;

            double target = hovered ? 1 : 0;
            double smoothing = 1 - Math.exp(-delta * 10);

            hoverProgress += (target - hoverProgress) * smoothing;

            double seconds = now / 1_000_000_000.0;

            model.setScale(data.getDisplay().getScale() * (1 + hoverProgress * 0.035));
            model.setRotation(new V3(0, data.getYaw() + Math.sin(seconds * 1.6) * hoverProgress * 2, 0));
        }

        @Override
        public void render(double partialTicks, double mouseX, double mouseY) {
        }
    }
}