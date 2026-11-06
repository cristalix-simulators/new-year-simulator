package dev.jhonnik.newyear.cat;

import com.google.gson.JsonObject;
import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.Mod;
import dev.jhonnik.newyear.ui.FeatureMenu;
import dev.jhonnik.newyear.ui.OpenFeatureMenuPayload;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.render.RenderTickPre;
import dev.xdark.clientapi.gui.ingame.ChatScreen;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.util.GLUtils;
import org.lwjgl.input.Mouse;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;

public final class CatManager implements Bean {

    private final MainHud mainHud;
    private final Image hud = new Image();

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

        hud.setSize(new V3(128, 128));
        hud.setOriginAndAlign(Relative.BOTTOM);
        hud.setInteractive(false);
        hud.setSkipRenderIfTextureNotLoaded(true);
        hud.setSkipRenderWhenDebugInfoOpen(true);
        hud.setSkipRenderWhenPlayerListOpen(true);
        hud.setEnabled(false);
    }

    public void attach() {
        if (menu != null) return;

        FeatureMenu screen = new FeatureMenu("Котики");
        menu = new CatMenu(screen, this);
        screen.setContent(menu);
        screen.setFooter(java.util.Collections.singletonList(
                "Откройте чат и перетащите котика левой кнопкой мыши"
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

        Overlay.add(hud);

        MessageService.registerListener(
                CatPayload.class,
                CatPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> accept(payload))
        );

        Enginex.registerEvent(GameTickPre.class, event -> tick());
        Enginex.registerEvent(RenderTickPre.class, event -> render());
        Enginex.registerEvent(MousePress.class, event -> {
            if (!active || event.getButton() != 0) return;
            if (!event.getState()) {
                if (dragging) {
                    finishDrag();
                    event.setCancelled(true);
                }
                return;
            }
            if (isChatOpen() && hud.isEnabled() && isMouseOverHud()) {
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

        try {
            MessageService.get().sendJson(CatPayload.REQUEST_CHANNEL, pending);
        } catch (RuntimeException exception) {
            pending = null;
            nextRefreshAt = System.nanoTime() + 2_000_000_000L;

            if (menu != null) {
                menu.updateAction();
                menu.showError("Не удалось отправить запрос");
            }

            LoggerUtils.error("Failed to send cat request", exception);
        }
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
                menu.showError("Нет ответа сервера. Обновляем состояние...");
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

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(Math.max(min, max), value));
    }

    private void finishDrag() {
        if (!dragging) return;
        dragging = false;
        if (!Double.isFinite(hudX) || !Double.isFinite(hudY)) return;
        JsonObject data = Mod.get().getData();
        data.addProperty("catHudX", hudX);
        data.addProperty("catHudY", hudY);
    }

    private void loadPosition() {
        JsonObject data = Mod.get().getData();
        try {
            if (data.has("catHudX") && data.has("catHudY")) {
                double x = data.get("catHudX").getAsDouble();
                double y = data.get("catHudY").getAsDouble();
                if (Double.isFinite(x) && Double.isFinite(y)) {
                    hudX = clamp(x, 0, 1);
                    hudY = clamp(y, 0, 1);
                }
            }
        } catch (RuntimeException exception) {
            resetPosition();
        }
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
