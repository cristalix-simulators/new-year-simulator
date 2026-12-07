package dev.jhonnik.newyear.patron;


import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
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
    private final PatronHoverCard hoverInfo = new PatronHoverCard();

    private final List<PodiumView> podiumModels = new ArrayList<>();

    private PatronPayload.State state;
    private PatronPayload.Podiums podiums;
    private PatronPayload.Request pending;

    private long sentAt;
    private World world;

    private boolean active;
    private boolean rollAfterRefresh;
    private boolean previousRightDown;

    static Color rarityColor(String value) {
        for (Rarity rarity : Rarity.values()) {
            if (rarity.getColoredDisplayName().equals(value)) {
                Color color = HasRarityElement.fromRarity(rarity);

                return color == null ? Palette.WHITE_86.clone() : color.clone();
            }
        }

        return Palette.WHITE_86.clone();
    }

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

        MessageService.get().sendJson(PatronPayload.REQUEST_CHANNEL, pending);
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

        boolean autoRoll = shouldRoll && Enginex.getCurrentScreen() == menu;

        if (!autoRoll) {
            menu.apply(payload);
        }

        if (openingPodium && hasError) {
            hoverInfo.showError(payload.getError());
        }

        if (payload.isOpenMenu()) {
            clearHover();
            menu.open();

            if (payload.getSelectedSlot() != null) {
                menu.focusPodium(payload.getSelectedSlot());
            }
        }

        if (autoRoll) {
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
            hoverInfo.hide();
        } else {
            hoverInfo.show(target.data);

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
        hoverInfo.hide();

        for (PodiumView view : podiumModels) {
            view.hovered = false;
        }
    }

    private void clearPodiums() {
        clearHover();

        for (PodiumView view : podiumModels) {
            WorldContext.remove(view);

            view.dispose();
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

    private static final class PodiumView extends AbstractElement<PodiumView> {

        private final PatronPayload.Podium data;
        private final List<ModelDisplay> displays = new ArrayList<>();
        private final List<WorldBedrockModel> models = new ArrayList<>();

        private WorldBedrockModel model;
        private int modelIndex = -1;

        private boolean hovered;

        private PodiumView(PatronPayload.Podium data) {
            this.data = data;

            setOrigin(new V3(0.5, 0, 0.5));
            setPos(new V3(data.getX(), data.getY(), data.getZ()));

            setSize(new V3(2, 2.6, 2));
            setRenderSize(new V3(32, 41.6, 32));

            setInteractive(true);
            setWorldRenderDistance(96);
            setEnableFrustumCulling(false);

            ModelDisplay podiumDisplay = data.getDisplay();

            if (podiumDisplay != null && podiumDisplay.isValid()) {
                displays.add(podiumDisplay);
            }

            for (ModelDisplay display : displays) {
                models.add(createModel(display));
            }

            if (!models.isEmpty()) {
                showModel(0);
            }

        }

        private WorldBedrockModel createModel(final ModelDisplay display) {
            WorldBedrockModel result = new WorldBedrockModel(display.getPath()) {
                @Override
                public String getForceTexture() {
                    return display.getTexturePath();
                }
            };

            result.setAlign(new V3(0.5, 0, 0.5));
            result.setRotation(new V3(0, data.getYaw(), 0));
            result.setScale(display.getScale());
            result.setAnimation(display.getAnimation());

            result.setInteractive(false);
            result.setWorldRenderDistance(96);
            result.setEnableFrustumCulling(false);

            return result;
        }

        private void showModel(int index) {
            if (modelIndex == index) {
                return;
            }

            if (model != null) {
                removeChild(model);
            }

            modelIndex = index;
            model = models.get(index);

            addChild(model);
        }

        private void dispose() {
            if (model != null) {
                removeChild(model);
                model = null;
            }

            for (WorldBedrockModel cached : models) {
                if (cached.getModel() != null) {
                    cached.getModel().resetContext(cached.getRenderId());
                }
            }

            models.clear();
            displays.clear();
            modelIndex = -1;
        }

        @Override
        public void render(double partialTicks, double mouseX, double mouseY) {
        }
    }
}
