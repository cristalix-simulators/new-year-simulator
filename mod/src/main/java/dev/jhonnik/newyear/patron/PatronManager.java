package dev.jhonnik.newyear.patron;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.particle.Particle;
import dev.xdark.clientapi.render.bedrock.BedrockRenderContext;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.texture.DynamicTexture;
import dev.xdark.clientapi.texture.RenderEngine;
import dev.xdark.clientapi.util.ParticleType;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.MutableV3;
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

    private static Color rarityColor(String value) {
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

    private static final class HoverInfo extends Container {

        private static final double WIDTH = 264;
        private static final double INSET = 14;
        private static final double CONTENT_WIDTH = WIDTH - INSET * 2;
        private static final Color WHITE = Palette.WHITE;
        private static final Color MUTED = Palette.GRAY_LIGHT;
        private static final Color GOLD = Palette.YELLOW_LIGHT;
        private static final Color GREEN = Palette.GREEN_LIGHT;
        private static final Color RED = Palette.RED_LIGHT;

        private final CarvedRectangle shadow = panel("#080C12").setAlpha(0.30);
        private final CarvedRectangle background = panel("#17202B")
                .setOutline(1)
                .setOutlineColor(new Color("#344152"));
        private final Rectangle accent = new Rectangle().setInteractive(false);
        private final CarvedRectangle[] slotMarks = new CarvedRectangle[3];
        private final Text[] slotNumbers = new Text[3];
        private final Text heading = text(0.67, MUTED).setValue("ПОКРОВИТЕЛИ");
        private final Text name = text(1.1, WHITE).setFont(Font.MINECRAFT_FIVE);
        private final Text rarity = text(0.78, MUTED);
        private final Text equipped = text(0.72, GREEN).setValue("Установлен");
        private final CarvedRectangle details = panel("#1D2936");
        private final Text detailsTitle = text(0.62, MUTED).setValue("БОНУСЫ");
        private final Text description = text(0.86, WHITE);
        private final Text measure = new Text();
        private final Container footer = new Container().setInteractive(false);
        private final Text rightClick = text(1, Palette.CYAN_LIGHT).setValue("\uE3FF");
        private final Rectangle separator = new Rectangle()
                .setColor(new Color("#344152"))
                .setAlpha(0.7)
                .setInteractive(false);
        private final Text action = text(0.8, WHITE);

        private PatronPayload.Podium shown;
        private String error;
        private String shownAction;
        private boolean shownPending;
        private boolean shownError;
        private long errorExpiresAt;
        private long appearedAt;
        private double footerY;

        private HoverInfo() {
            setOriginAndAlign(Relative.RIGHT);
            setPos(new V3(-20, 8));
            setInteractive(false);
            setSkipRenderWhenPlayerListOpen(true);
            setSkipRenderWhenDebugInfoOpen(true);
            setEnabled(false);

            heading.setPos(new V3(INSET, 13));
            name.setPos(new V3(INSET, 34));
            equipped.setOriginAndAlign(Relative.TOP_RIGHT);
            detailsTitle.setPos(new V3(10, 9));
            description.setPos(new V3(10, 10));
            details.addChild(detailsTitle, description);

            rightClick.setPos(new V3(0, 10));
            action.setPos(new V3(22, 11));

            footer.addChild(separator, rightClick, action);

            addChild(shadow, background, accent, heading, name, rarity, equipped, details, footer);

            for (int index = 0; index < slotMarks.length; index++) {
                slotNumbers[index] = text(0.65, MUTED)
                        .setValue(String.valueOf(index + 1))
                        .setOriginAndAlign(Relative.CENTER);
                slotMarks[index] = panel("#202B39")
                        .setSize(new V3(17, 16))
                        .setPos(new V3(WIDTH - INSET - 59 + index * 21, 10));
                slotMarks[index].addChild(slotNumbers[index]);
                addChild(slotMarks[index]);
            }

            registerEvent(PreTransformEvent.class, event -> animate());
        }

        private static CarvedRectangle panel(String color) {
            return new CarvedRectangle()
                    .setColor(new Color(color))
                    .setCarveSize(3)
                    .setInteractive(false);
        }

        private static Text text(double scale, Color color) {
            return new Text()
                    .setScale(scale)
                    .setColor(color)
                    .setOriginAndAlign(Relative.TOP_LEFT)
                    .setInteractive(false);
        }

        private void update(PatronPayload.Podium data, boolean pending) {
            if (!isEnabled()) {
                appearedAt = System.nanoTime();
            }

            if (!Objects.equals(shown, data)) {
                shown = data;
                error = null;
                errorExpiresAt = 0;
                shownAction = null;
                applyContent(data);
            }

            boolean hasError = error != null && System.nanoTime() < errorExpiresAt;
            if (!hasError) {
                error = null;
            }

            String value = hasError ? error
                    : pending ? "Открытие меню"
                    : !data.isUnlocked() ? data.getSlot() == 2 ? "Открыть слот" : "Посмотреть условия"
                    : data.isEmpty() ? "Выбрать покровителя" : "Открыть покровителя";

            if (!Objects.equals(shownAction, value) || shownPending != pending || shownError != hasError) {
                shownAction = value;
                shownPending = pending;
                shownError = hasError;
                action.setColor(hasError ? RED : pending ? MUTED : WHITE);
                wrap(action, value, CONTENT_WIDTH - 22, 0.8, 2);
                rightClick.setAlpha(pending || hasError ? 0.45 : 1);
                updateSize(Math.max(32, action.getSize().getY() * 0.8 + 20));
            }
        }

        private void applyContent(PatronPayload.Podium data) {
            boolean occupied = !data.isEmpty();

            String slotName = data.getSlot() == 0 ? "Основной слот" : data.getSlot() == 1 ? "Квестовый слот" : "Донатный слот";

            Color currentAccent = occupied ? rarityColor(data.getRarity()) : data.getSlot() == 2 ? GOLD : Palette.CYAN_LIGHT;

            accent.setColor(currentAccent);

            for (int index = 0; index < slotMarks.length; index++) {
                boolean selected = index == data.getSlot();

                slotMarks[index].setColor(selected ? currentAccent : new Color("#202B39"));

                slotNumbers[index].setColor(selected ? new Color("#17202B") : MUTED);
            }

            String title = occupied ? plain(data.getDisplayName()) : slotName;

            if (title.isEmpty()) {
                title = "Покровитель";
            }

            name.setColor(WHITE);
            wrap(name, title, CONTENT_WIDTH, 1.1, 2);

            double nameBottom = 34 + Math.max(11, name.getSize().getY() * 1.1);

            rarity.setEnabled(occupied);
            equipped.setEnabled(occupied);
            details.setEnabled(occupied);

            if (!occupied) {
                footerY = nameBottom + 14;
                footer.setPos(new V3(INSET, footerY));
                separator.setSize(new V3(CONTENT_WIDTH, 1));
                return;
            }

            double metadataY = nameBottom + 7;

            rarity.setPos(new V3(INSET, metadataY));
            rarity.setColor(currentAccent);
            rarity.setValue(plain(data.getRarity()));
            rarity.setClientAutoSkip((CONTENT_WIDTH - 78) / 0.78);

            equipped.setPos(new V3(-INSET, metadataY));

            detailsTitle.setEnabled(true);
            description.setPos(new V3(10, 23));
            description.setColor(WHITE);

            List<String> lines = new ArrayList<>();

            if (data.getStats() != null) {
                for (String stat : data.getStats()) {
                    if (stat != null && !stat.trim().isEmpty()) {
                        lines.add(stat);
                    }
                }
            }

            String body = lines.isEmpty() ? "Нет дополнительных бонусов" : String.join("\n", lines);

            wrap(description, body, CONTENT_WIDTH - 20, 0.86, 4);

            double detailsHeight = Math.max(35, description.getSize().getY() * 0.86 + 33);

            double detailsY = metadataY + 19;

            details.setPos(new V3(INSET, detailsY));
            details.setSize(new V3(CONTENT_WIDTH, detailsHeight));

            footerY = detailsY + detailsHeight + 10;
            footer.setPos(new V3(INSET, footerY));
            separator.setSize(new V3(CONTENT_WIDTH, 1));
        }

        private void updateSize(double footerHeight) {
            double height = footerY + footerHeight + 5;
            setSize(new V3(WIDTH, height));
            background.setSize(new V3(WIDTH, height));
            shadow.setPos(new V3(0, 3));
            shadow.setSize(new V3(WIDTH, height));
            accent.setPos(new V3(0, 12));
            accent.setSize(new V3(2, height - 24));
            footer.setSize(new V3(CONTENT_WIDTH, footerHeight));
        }

        private void wrap(Text target, String value, double width, double scale, int maxLines) {
            measure.setFont(target.getFont());
            measure.setScale(1);
            double available = width / scale;
            List<String> lines = new ArrayList<>();
            boolean truncated = false;
            String[] paragraphs = value.replace("\r", "").split("\n", -1);

            outer:
            for (String paragraph : paragraphs) {
                if (lines.size() >= maxLines) {
                    truncated = true;
                    break;
                }
                String line = "";
                for (String word : paragraph.trim().split("\\s+")) {
                    String candidate = line.isEmpty() ? word : line + " " + word;
                    measure.setValue(candidate);
                    if (!line.isEmpty() && measure.getSize().getX() > available) {
                        lines.add(line);
                        if (lines.size() >= maxLines) {
                            truncated = true;
                            break outer;
                        }
                        line = word;
                    } else {
                        line = candidate;
                    }
                }
                if (lines.size() >= maxLines) {
                    truncated = true;
                    break;
                }
                lines.add(line);
            }

            if (truncated && !lines.isEmpty()) {
                String last = lines.get(lines.size() - 1);
                measure.setValue(last + "...");
                while (!last.isEmpty() && measure.getSize().getX() > available) {
                    last = last.substring(0, last.length() - 1);
                    measure.setValue(last + "...");
                }
                if (last.endsWith("§")) {
                    last = last.substring(0, last.length() - 1);
                }
                lines.set(lines.size() - 1, last + "...");
            }
            target.setScale(scale);
            target.setClientAutoSkip(available);
            target.setValue(String.join("\n", lines));
        }

        private static String plain(String value) {
            return value == null ? "" : value.replaceAll("§[0-9a-fk-orxA-FK-ORX]", "").trim();
        }

        private void animate() {
            double progress = Math.max(0, Math.min(1, (System.nanoTime() - appearedAt) / 160_000_000.0));
            double eased = 1 - Math.pow(1 - progress, 3);
            double screenWidth = Overlay.get().getSize().getX();
            double screenHeight = Overlay.get().getSize().getY();
            double scale = 1;
            if (screenWidth > 0 && screenHeight > 0) {
                scale = Math.max(0.1, Math.min(1, Math.min(
                        screenWidth * 0.42 / WIDTH,
                        Math.max(1, screenHeight - 48) / Math.max(1, getSize().getY())
                )));
            }
            setScale(scale);
            setAlpha(eased);
            setPos(new V3(-20 + 8 * (1 - eased), 8));
        }

        private void showError(String message) {
            error = plain(message);
            errorExpiresAt = System.nanoTime() + 3_000_000_000L;
        }
    }

    private static final class PodiumView extends AbstractElement<PodiumView> {

        private final PatronPayload.Podium data;
        private final List<ModelDisplay> displays = new ArrayList<>();
        private final List<WorldBedrockModel> models = new ArrayList<>();

        private WorldBedrockModel model;
        private int modelIndex = -1;
        private ResourceLocation placeholderTexture;
        private DynamicTexture projectionTexture;
        private final float[] projectionEdges = new float[256 * 64];
        private final float[] projectionHeight = new float[256 * 64];
        private long projectionFrame = -1;
        private long particleFrame = -1;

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
            final float[] tint = data.isEmpty()
            ? data.getSlot() == 2 ? new float[]{
                1f, 0.78f, 0.38f
            }
            : data.getSlot() == 1 ? new float[]{
                0.38f, 0.82f, 1f
            }
            : new float[]{
                0.70f, 0.80f, 0.92f
            }
                    : null;
            WorldBedrockModel result = new WorldBedrockModel(display.getPath()) {
                @Override
                public String getForceTexture() {
                    return tint == null ? display.getTexturePath() : null;
                }

                @Override
                public ResourceLocation getForcedSkinLocation() {
                    return tint == null ? null : getPlaceholderTexture(tint);
                }

                @Override
                public void pre(BedrockRenderContext context) {
                    super.pre(context);
                    GlStateManager.color(1, 1, 1, 1);
                }

                @Override
                public void post(BedrockRenderContext context) {
                    try {
                        super.post(context);
                    } finally {
                        GlStateManager.resetColor();
                    }
                }
            };

            result.setAlign(new V3(0.5, 0, 0.5));
            result.setRotation(new V3(0, data.getYaw(), 0));
            result.setScale(display.getScale());
            result.setAnimation(data.isEmpty() ? "black.pose" + (data.getSlot() + 1) : display.getAnimation());

            result.setInteractive(false);
            result.setWorldRenderDistance(96);
            result.setEnableFrustumCulling(false);

            return result;
        }

        private ResourceLocation getPlaceholderTexture(float[] tint) {
            if (placeholderTexture == null) {

                projectionBox(0, 0, 8, 8, 8, 24);
                projectionBox(16, 16, 8, 12, 4, 12);
                projectionBox(40, 16, 3, 12, 4, 12);
                projectionBox(32, 48, 3, 12, 4, 12);
                projectionBox(0, 16, 4, 12, 4, 0);
                projectionBox(16, 48, 4, 12, 4, 0);
                RenderEngine engine = Enginex.getClientApi().renderEngine();
                projectionTexture = engine.newDynamicTexture(256, 64, new int[256 * 64]);
                placeholderTexture = engine.getDynamicTextureLocation("nye_patron_placeholder_" + data.getSlot(),
                        projectionTexture);
            }
            updateProjection(tint);
            return placeholderTexture;
        }

        private void projectionBox(int u, int v, int w, int h, int d, int bottom) {
            projectionFace(u + d, v, w, d, bottom + h, 0);
            projectionFace(u + d + w, v, w, d, bottom, 0);
            projectionFace(u, v + d, d, h, bottom, h);
            projectionFace(u + d, v + d, w, h, bottom, h);
            projectionFace(u + d + w, v + d, d, h, bottom, h);
            projectionFace(u + 2 * d + w, v + d, w, h, bottom, h);
        }

        private void projectionFace(int u, int v, int w, int h, int bottom, int bodyHeight) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int index = (v + y) * 256 + u + x;
                    int edge = Math.min(Math.min(x, w - 1 - x), Math.min(y, h - 1 - y));
                    projectionEdges[index] = edge == 0 ? 0.65f : edge == 1 ? 0.16f : 0;
                    projectionHeight[index] = (bottom + bodyHeight * (1 - (y + 0.5f) / h)) / 32f;
                }
            }
        }

        private void updateProjection(float[] tint) {
            long now = System.nanoTime();
            long frame = now / 100_000_000L;
            if (projectionFrame == frame) {
                return;
            }
            projectionFrame = frame;
            double time = now / 1_000_000_000.0;
            double scan = (time / 3 + data.getSlot() * 0.23) % 1.4 - 0.2;
            float pulse = (float) (0.88 + 0.12 * Math.sin(time * 2));
            int[] pixels = projectionTexture.getTextureData();

            for (int i = 0; i < Math.min(pixels.length, projectionHeight.length); i++) {
                double distance = Math.abs(projectionHeight[i] - scan);
                float beam = (float) Math.max(0, 1 - distance / 0.085);
                float strength = Math.min(1, 0.12f + projectionEdges[i] * pulse + beam * 0.65f);
                int red = Math.round(255 * Math.min(1, tint[0] * strength + beam * 0.12f));
                int green = Math.round(255 * Math.min(1, tint[1] * strength + beam * 0.12f));
                int blue = Math.round(255 * Math.min(1, tint[2] * strength + beam * 0.12f));
                pixels[i] = 0xFF000000 | red << 16 | green << 8 | blue;
            }
            projectionTexture.updateDynamicTexture();

            long particleTick = now / 350_000_000L;
            if (particleFrame == particleTick || Enginex.getMinecraft().getPlayer() == null) {
                return;
            }
            particleFrame = particleTick;
            MutableV3 player = Enginex.getGameSettings().getInterpolatedPlayerPos();
            double dx = player.getX() - data.getX();
            double dz = player.getZ() - data.getZ();
            if (dx * dx + dz * dz > 256) {
                return;
            }
            double angle = time * 1.3 + data.getSlot() * 2;
            Particle particle = Enginex.getMinecraft().getParticleManager().spawnEffectParticle(
                    ParticleType.END_ROD,
                    data.getX() + Math.cos(angle) * 0.48,
                    data.getY() + 0.3 + (Math.sin(time * 0.7) + 1) * 0.7,
                    data.getZ() + Math.sin(angle) * 0.48, 0, 0.015, 0);
            if (particle != null) {
                particle.setColor(tint[0], tint[1], tint[2], 0.7f);
                particle.multiplyScaleBy(0.55f);
                particle.setMaxAge(18);
            }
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

            if (placeholderTexture != null) {
                Enginex.getClientApi().renderEngine().deleteTexture(placeholderTexture);
                placeholderTexture = null;
                projectionTexture = null;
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
