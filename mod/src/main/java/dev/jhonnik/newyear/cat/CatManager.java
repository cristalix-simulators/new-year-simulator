package dev.jhonnik.newyear.cat;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.jhonnik.newyear.resource.ResourcePickupPayload;
import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.Mod;
import dev.jhonnik.newyear.ui.FeatureMenu;
import dev.jhonnik.newyear.ui.OpenFeatureMenuPayload;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.input.MouseWheel;
import dev.xdark.clientapi.event.render.RenderTickPre;
import dev.xdark.clientapi.gui.ingame.ChatScreen;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.util.GLUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import static dev.jhonnik.newyear.ui.NewYearMath.clamp;

public final class CatManager implements Bean {

    private static final double HUD_SIZE = 128;

    private final MainHud mainHud;
    private final Image hud = new Image();
    private final CarvedRectangle statPlate = new CarvedRectangle();
    private final Text statText = new Text();
    private HudStat hudStat = HudStat.FLOWERS;
    private double hudScale = 1;
    private long flowersCollected;
    private long woodCollected;
    private long giftsDelivered;

    private final Map<Image, CatPayload.Cat> bindings = new WeakHashMap<>();
    private final Map<Image, CatPayload.Cat> animated = new HashMap<>();
    private final Map<Image, ResourceLocation> loaded = new WeakHashMap<>();

    private final long animationStartedAt = System.nanoTime();

    private CatMenu menu;
    private CatPayload state;
    private CatPayload.Request pending;

    private CatPayload.Cat hudCat;
    private Object world;
    private UUID owner;

    private long generation;
    private long requestedAt;
    private long nextRefreshAt;

    private boolean active;
    private boolean dragging;
    private double grabX;
    private double grabY;
    private double hudX = Double.NaN;
    private double hudY = Double.NaN;

    public CatManager(MainHud mainHud) {
        this.mainHud = mainHud;

        statPlate.setOriginAndAlign(Relative.BOTTOM);
        statPlate.setColor(NewYearMenuTheme.CAT_STAT_PANEL);
        statPlate.setOutlineColor(NewYearMenuTheme.CAT_STAT_BORDER);
        statPlate.setCarveSize(2);
        statPlate.setInteractive(false);
        statText.setOriginAndAlign(Relative.CENTER);
        statText.setInteractive(false);
        statText.setClientAutoSkip((HUD_SIZE - 12) / (2 * 0.7));
        statPlate.addChild(statText);
        statPlate.registerEvent(gg.cristalix.enginex.event.tick.PreTransformEvent.class, event -> {
            double scale = hud.getSizeX() / HUD_SIZE;
            statPlate.setSize(new V3(HUD_SIZE * scale, statText.getScaledSizeY() + 5 * scale));
        });
        hud.addChild(statPlate);
        updateStatPlate();
        hud.setOriginAndAlign(Relative.BOTTOM);
        hud.setInteractive(false);
        hud.setSkipRenderIfTextureNotLoaded(true);
        hud.setSkipRenderWhenDebugInfoOpen(true);
        hud.setEnabled(false);
    }

    public void attach() {
        if (menu != null) return;

        FeatureMenu screen = new FeatureMenu(NewYearI18n.CAT_CAT_MANAGER_CATS);
        menu = new CatMenu(screen, this);
        screen.setContent(menu);
        screen.setFooter(Arrays.asList(
                NewYearI18n.CAT_CAT_MANAGER_MOVE_IN_CHAT,
                NewYearI18n.CAT_CAT_MANAGER_SWITCH_STAT,
                NewYearI18n.CAT_CAT_MANAGER_CTRL_SIZE
        ));
        screen.setOnOpen(menu::open);
        MessageService.registerListener(OpenFeatureMenuPayload.class, OpenFeatureMenuPayload.CHANNEL,
                payload -> {
                    if ("cats".equals(payload.getMenu())) {
                        Enginex.getMinecraft().execute(screen::open);
                    }
                });

        if (state != null) {
            menu.apply(state);
        }
    }

    @Override
    public void init() {
        active = true;
        loadPosition();
        loadHudPreferences();

        Overlay.add(hud);

        MessageService.registerListener(
                CatPayload.class,
                CatPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> accept(payload))
        );

        MessageService.registerListener(ResourcePickupPayload.class, ResourcePickupPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> acceptPickup(payload)));

        MessageService.registerListener(Long.class, CatPayload.DELIVERED_GIFTS_CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> {
                    if (!active || payload == null || !checkSession()) return;
                    giftsDelivered = Math.max(giftsDelivered, payload);
                    updateStatPlate();
                }));

        Enginex.registerEvent(MouseWheel.class, event -> {
            if (!canEditHud() || dragging || event.getWheel() == 0
                    || !(Keyboard.isKeyDown(Keyboard.KEY_LCONTROL)
                    || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) return;
            hudScale = clamp(hudScale + Math.signum(event.getWheel()) * 0.1, 1, 2);
            Mod.get().getData().addProperty("catHudScale", hudScale);
            updateHudSize();
            positionHud();
            event.setCancelled(true);
        });
        Enginex.registerEvent(GameTickPre.class, event -> tick());
        Enginex.registerEvent(RenderTickPre.class, event -> render());
        Enginex.registerEvent(MousePress.class, event -> {
            if (event.getButton() == 1 && event.getState() && !dragging && canEditHud()) {
                HudStat[] options = HudStat.values();
                selectHudStat(options[(hudStat.ordinal() + 1) % options.length]);
                event.setCancelled(true);
                return;
            }
            if (!active || event.getButton() != 0) return;
            if (!event.getState()) {
                if (dragging) {
                    finishDrag();
                    event.setCancelled(true);
                }
                return;
            }
            if (canEditHud()) {
                double x = mouseX();
                double y = mouseY();
                grabX = x - (Overlay.get().getSizeX() / 2 + hud.getPosX() - hud.getSizeX() / 2);
                grabY = y - (Overlay.get().getSizeY() + hud.getPosY() - hud.getSizeY());
                dragging = true;
                event.setCancelled(true);
            }
        });
    }

    public CatPayload getState() {
        return state;
    }

    public boolean isBusy() {
        return pending != null;
    }

    public void refresh() {
        request(CatPayload.Action.STATE, null, 0);
    }

    public void request(CatPayload.Action action, String catId, long quotedPrice) {
        if (!active || pending != null || !checkSession()) {
            return;
        }

        pending = new CatPayload.Request(UUID.randomUUID(), action, catId, quotedPrice);

        requestedAt = System.nanoTime();

        if (menu != null) menu.updateAction();

        MessageService.get().sendJson(CatPayload.REQUEST_CHANNEL, pending);
    }

    private void accept(CatPayload payload) {
        if (!active || payload == null || !checkSession() || !owner.equals(payload.getPlayerId())) {
            return;
        }

        boolean matching = pending != null && pending.getRequestId().equals(payload.getRequestId());

        boolean push = payload.getRequestId() == null && state != null;

        if (!matching && !push) return;

        if (matching) pending = null;

        if (state == null || payload.getRevision() > state.getRevision()) {
            state = payload;
            flowersCollected = Math.max(flowersCollected, payload.getFlowersCollected());
            woodCollected = Math.max(woodCollected, payload.getWoodCollected());
            giftsDelivered = Math.max(giftsDelivered, payload.getGiftsDelivered());
            updateStatPlate();
            updateHud();

            if (menu != null) menu.apply(state);
        }

        if (menu != null) {
            menu.updateAction();

            if (matching && payload.getError() != null) {
                menu.showError(payload.getError());
            }
        }
    }

    private void acceptPickup(ResourcePickupPayload payload) {
        if (!active || payload == null || payload.getKey() == null || !checkSession()) return;

        if (payload.getKey().startsWith("flower:")) {
            flowersCollected = Math.max(flowersCollected, payload.getTotalCollected());
        } else if (payload.getKey().startsWith("wood:")) {
            woodCollected = Math.max(woodCollected, payload.getTotalCollected());
        } else {
            return;
        }
        updateStatPlate();
    }

    private void updateStatPlate() {
        statPlate.setEnabled(hudStat != HudStat.HIDDEN);
        if (hudStat == HudStat.FLOWERS) {
            statText.setValue(SimulatorI18n.of(NewYearI18n.CAT_CAT_MANAGER_FLOWERS_STAT, flowersCollected));
        } else if (hudStat == HudStat.WOOD) {
            statText.setValue(SimulatorI18n.of(NewYearI18n.CAT_CAT_MANAGER_WOOD_STAT, woodCollected));
        } else if (hudStat == HudStat.GIFTS) {
            statText.setValue(SimulatorI18n.of(NewYearI18n.CAT_CAT_MANAGER_DELIVERIES_STAT, giftsDelivered));
        }
    }

    private void updateHudSize() {
        double width = Overlay.get().getSizeX();
        double height = Overlay.get().getSizeY();
        double size = HUD_SIZE * hudScale;
        if (width > 0 && height > 0) size = Math.min(size, Math.min(width, height));
        if (hud.getSizeX() == size) return;

        double scale = size / HUD_SIZE;
        hud.setSize(new V3(size, size));
        statPlate.setOutline(scale);
        statPlate.setPos(new V3(0, -4 * scale));
        statText.setScale(0.7 * scale);
    }

    private boolean canEditHud() {
        return active && isChatOpen() && hud.isEnabled() && isMouseOverHud();
    }

    private void updateHud() {
        CatPayload.Cat next = null;

        for (CatPayload.Cat cat : state.getCats()) {
            if (cat.isOwned()
                    && cat.getId().equals(state.getEquippedCatId())) {
                next = cat;
                break;
            }
        }

        if (Objects.equals(hudCat, next)) return;

        hudCat = next;
        showImage(hud, next, true);
    }

    public void showImage(Image image, CatPayload.Cat cat, boolean animate) {
        if (cat == null) {
            bindings.remove(image);
            animated.remove(image);
            loaded.remove(image);
            image.setEnabled(false);
            return;
        }

        if (cat.equals(bindings.get(image)) && loaded.containsKey(image)) {
            return;
        }

        bindings.put(image, cat);
        loaded.remove(image);

        if (animate) {
            animated.put(image, cat);
        } else {
            animated.remove(image);
        }

        image.setEnabled(false);
        image.setInteractive(false);
        image.setSkipRenderIfTextureNotLoaded(true);

        long expectedGeneration = generation;
        String texture = cat.getTexture();

        CompletableFuture<ResourceLocation> future =
                texture.startsWith("https://") || texture.startsWith("http://")
                        ? Enginex.getTextureManager().loadStaticTextureFromUrl(texture, "storage:" + texture)
                        : CompletableFuture.completedFuture(ResourceLocation.of(texture));

        future.whenComplete((location, error) ->
                Enginex.getMinecraft().execute(() -> {
                    if (!active || generation != expectedGeneration || bindings.get(image) != cat) {
                        return;
                    }

                    if (error != null || location == null) {

                        if (error != null) {
                            LoggerUtils.error(
                                    "Failed to load cat texture: " + texture,
                                    error
                            );
                        }

                        return;
                    }

                    loaded.put(image, location);
                    image.setTexture(location);
                    setFrame(image, cat, 0);
                    image.setEnabled(true);
                })
        );
    }

    private void tick() {
        if (!active || !checkSession()) return;

        long now = System.nanoTime();

        if (pending != null && now - requestedAt >= 8_000_000_000L) {
            pending = null;

            if (menu != null) {
                menu.updateAction();
                menu.showError(NewYearI18n.CAT_CAT_MANAGER_NO_RESPONSE);
            }

            refresh();
            return;
        }

        if (state == null && pending == null && now >= nextRefreshAt) {
            nextRefreshAt = now + 2_000_000_000L;
            refresh();
        }
    }

    private boolean checkSession() {
        Object currentWorld = Enginex.getMinecraft().getWorld();

        UUID currentOwner = Enginex.getMinecraft().getPlayer() == null ? null : Enginex.getPlayer().getUniqueID();

        if (world != currentWorld || !Objects.equals(owner, currentOwner)) {
            world = currentWorld;
            owner = currentOwner;

            generation++;
            state = null;
            pending = null;
            hudCat = null;
            nextRefreshAt = 0;
            flowersCollected = 0;
            woodCollected = 0;
            giftsDelivered = 0;
            updateStatPlate();

            bindings.clear();
            animated.clear();
            loaded.clear();
            hud.setEnabled(false);
            finishDrag();

            if (menu != null) menu.reset();
        }

        return world != null && owner != null;
    }

    private void render() {
        if (!active) return;

        boolean chat = isChatOpen();
        boolean visible = hudCat != null
                && loaded.containsKey(hud)
                && Enginex.getMinecraft().getPlayer() != null
                && Enginex.getMinecraft().getWorld() == world
                && Overlay.get().getSizeX() > 0
                && Overlay.get().getSizeY() > 0
                && mainHud.isEnabled()
                && !Enginex.getGameSettings().isClientHideGui()
                && (Enginex.getScreen() == null || chat)
                && Enginex.getCurrentScreen() == null;

        hud.setEnabled(visible);

        if (visible) {
            if (!dragging) updateHudSize();
            positionHud();
            if (dragging && chat && Mouse.isButtonDown(0)) {
                double width = Overlay.get().getSizeX();
                double height = Overlay.get().getSizeY();
                double x = clamp(mouseX() - grabX + hud.getSizeX() / 2,
                        hud.getSizeX() / 2, width - hud.getSizeX() / 2);
                double y = clamp(mouseY() - grabY + hud.getSizeY(), hud.getSizeY(), height);
                hudX = x / width;
                hudY = y / height;
                hud.setPos(new V3(x - width / 2, y - height));
            } else {
                finishDrag();
            }
        } else {
            finishDrag();
        }
        hud.setAlpha(dragging ? 0.85 : 1);
        hud.setOutline(visible && chat && (dragging || isMouseOverHud()) ? 1 : 0);

        long elapsed = System.nanoTime() - animationStartedAt;

        for (Map.Entry<Image, CatPayload.Cat> entry : animated.entrySet()) {
            Image image = entry.getKey();
            CatPayload.Cat cat = entry.getValue();

            if (!image.isEnabled() || !loaded.containsKey(image)) continue;

            int frames = Math.max(1, cat.getFrames());
            long duration = Math.max(1, cat.getFrameDurationMs()) * 1_000_000L;

            int frame = (int) ((elapsed / duration) % frames);
            setFrame(image, cat, frame);
        }
    }

    private boolean isChatOpen() {
        return Enginex.getScreen() instanceof ChatScreen;
    }

    private void positionHud() {
        double width = Overlay.get().getSizeX();
        double height = Overlay.get().getSizeY();
        if (width <= 0 || height <= 0) return;

        double x = width / 2;
        double barHeight = mainHud.getChildCount() == 0 ? 52
                : Math.max(52, mainHud.getChild(mainHud.getChildCount() - 1).getScaledSizeY()
                * mainHud.getScale().getY());
        double y = height + mainHud.getPosY() - barHeight - 2;
        if (Double.isFinite(hudX) && Double.isFinite(hudY)) {
            x = width * hudX;
            y = height * hudY;
        }
        x = clamp(x, hud.getSizeX() / 2, width - hud.getSizeX() / 2);
        y = clamp(y, hud.getSizeY(), height);
        hud.setPos(new V3(x - width / 2, y - height));
    }

    private double mouseX() {
        return GLUtils.getMouseX() / Overlay.get().getAbsoluteScale().getX();
    }

    private double mouseY() {
        return GLUtils.getMouseY() / Overlay.get().getAbsoluteScale().getY();
    }

    private boolean isMouseOverHud() {
        double left = Overlay.get().getSizeX() / 2 + hud.getPosX() - hud.getSizeX() / 2;
        double top = Overlay.get().getSizeY() + hud.getPosY() - hud.getSizeY();
        double x = mouseX();
        double y = mouseY();
        return x >= left && x <= left + hud.getSizeX() && y >= top && y <= top + hud.getSizeY();
    }

    private void finishDrag() {
        if (!dragging) return;
        dragging = false;
        if (!Double.isFinite(hudX) || !Double.isFinite(hudY)) return;
        JsonObject data = Mod.get().getData();
        data.addProperty("catHudX", hudX);
        data.addProperty("catHudY", hudY);
    }

    private void loadHudPreferences() {
        JsonObject data = Mod.get().getData();
        double scale = readNumber(data, "catHudScale");
        if (Double.isFinite(scale)) hudScale = clamp(scale, 1, 2);
        hudStat = readHudStat(data, hudStat);
        updateStatPlate();
    }

    private void loadPosition() {
        JsonObject data = Mod.get().getData();
        double x = readNumber(data, "catHudX");
        double y = readNumber(data, "catHudY");
        if (Double.isFinite(x) && Double.isFinite(y)) {
            hudX = clamp(x, 0, 1);
            hudY = clamp(y, 0, 1);
        } else if (data.has("catHudX") || data.has("catHudY")) {
            resetPosition();
        }
    }

    /**
     * A stored number, or {@code NaN} when it is missing. A value of another type is dropped.
     */
    private static double readNumber(JsonObject data, String key) {
        JsonElement element = data.get(key);
        if (element == null) {
            return Double.NaN;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsDouble();
        }
        data.remove(key);
        return Double.NaN;
    }

    private static HudStat readHudStat(JsonObject data, HudStat fallback) {
        JsonElement element = data.get("catHudStat");
        if (element == null) {
            return fallback;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String name = element.getAsString();
            for (HudStat stat : HudStat.values()) {
                if (stat.name().equals(name)) {
                    return stat;
                }
            }
        }
        data.remove("catHudStat");
        return fallback;
    }

    public void resetPosition() {
        dragging = false;
        hudX = Double.NaN;
        hudY = Double.NaN;
        JsonObject data = Mod.get().getData();
        data.remove("catHudX");
        data.remove("catHudY");
        positionHud();
    }

    private static void setFrame(Image image, CatPayload.Cat cat, int frame) {
        int frames = Math.max(1, cat.getFrames());

        image.setMinUV(new V3(frame / (double) frames, 0));
        image.setMaxUV(new V3((frame + 1) / (double) frames, 1));
    }

    HudStat getHudStat() {
        return hudStat;
    }

    void selectHudStat(HudStat stat) {
        hudStat = stat;
        Mod.get().getData().addProperty("catHudStat", stat.name());
        updateStatPlate();
        if (menu != null) menu.updateStatSelection();
    }

    enum HudStat {
        FLOWERS(NewYearI18n.COMMON_FLOWERS),
        WOOD(NewYearI18n.COMMON_WOOD),
        GIFTS(NewYearI18n.COMMON_DELIVERY),
        HIDDEN(NewYearI18n.CAT_CAT_MANAGER_HIDE);

        final String label;

        HudStat(String label) {
            this.label = label;
        }
    }

    @Override
    public void destroy() {
        finishDrag();
        active = false;
        generation++;

        pending = null;
        state = null;
        hudCat = null;

        bindings.clear();
        animated.clear();
        loaded.clear();

        Overlay.remove(hud);

        if (menu != null) menu.reset();
    }
}
