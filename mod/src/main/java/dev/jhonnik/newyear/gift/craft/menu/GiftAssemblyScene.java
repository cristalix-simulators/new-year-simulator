package dev.jhonnik.newyear.gift.craft.menu;

import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.gift.craft.*;
import dev.jhonnik.newyear.toy.Toy;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.bedrock.BedrockModel;
import dev.xdark.clientapi.render.bedrock.BedrockRenderContext;
import dev.xdark.clientapi.render.bedrock.BedrockRenderController;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

final class GiftAssemblyScene extends Container {

    static final double TOY_SOURCE_X = -14;
    private final Part table = new Part();
    private final Part gift = new Part();
    private final Part press = new Part();
    private final Part toy = new Part();
    private final Rectangle[] alignmentEdges = new Rectangle[4];
    private GiftCraftMenuPayload payload;
    private long clipUntil;
    private String nextHold;
    private long toyDropAt;
    private boolean toyDragging;
    private Toy previewToy;
    private double toyX = TOY_SOURCE_X, toyY, toyZ;
    private double boxX = 9, boxZ = 3;
    private long releaseAt;
    private long stampAt;
    private double pressure;
    private double releasePressure;

    GiftAssemblyScene() {
        setInteractive(false);
        for (int i = 0; i < alignmentEdges.length; i++) {
            alignmentEdges[i] = new Rectangle()
                    .setOrigin(new V3(0, 0.5))
                    .setInteractive(false)
                    .setEnabled(false);
            addChild(alignmentEdges[i]);
        }
        registerEvent(PreTransformEvent.class, event -> updateAlignmentZone());
    }

    void apply(GiftCraftMenuPayload next, GiftCraftMenuPayload previous) {
        payload = next;
        GiftAssemblySettings settings = next.getAssembly();
        table.load(settings.getTableModel(), null);
        gift.load(settings.model(next.getSelectedWrapping()), null);
        press.load(settings.getPressModel(), null);
        loadToy(next.getSelectedToy());
        boolean fresh = previous == null || !next.getSessionId().equals(previous.getSessionId())
                || previous.getSelectedWrapping() != next.getSelectedWrapping();
        if (fresh) {
            boxX = 9;
            boxZ = 3;
            clipUntil = toyDropAt = releaseAt = stampAt = 0;
            toyDragging = false;
            pressure = 0;
        }
        if (next.getStage() == GiftCraftStage.COMPONENTS) {
            resetToy();
            boxX = 9;
            boxZ = 3;
            gift.clip("idle_components");
            clipUntil = 0;
            return;
        }
        int count = next.getCompletedWrappingSteps();
        nextHold = GiftAssemblyVisuals.hold(next.getSelectedWrapping(), count);
        boolean advanced = !fresh && previous.getStage() == GiftCraftStage.ASSEMBLY && count > previous.getCompletedWrappingSteps();
        if (next.getSelectedWrapping() == GiftWrapping.PRESS) {
            if (next.getAssemblyPage() > 0 || count > 0) {
                boxX = boxZ = 0;
            }
            if (previous != null && previous.getStage() == GiftCraftStage.COMPONENTS && next.getStage() == GiftCraftStage.ASSEMBLY) {
                gift.clip("prepare_box");
                clipUntil = now() + 400;
            }
            if (previous != null && previous.getAssemblyPage() == 1 && next.getAssemblyPage() == 2) {
                releasePressure = pressure;
                press.clip("press_release");
                releaseAt = now() + 400;
                pressure = 0;
            }
            if (advanced && count == 3) {
                press.clip("stamp_down_up");
                stampAt = now();
                clipUntil = now() + 1000;
            }
        } else if (advanced) {
            GiftAssemblyStep action = GiftAssemblyRecipe.steps(next.getSelectedWrapping())[previous.getCompletedWrappingSteps()];
            String animation = GiftAssemblyVisuals.animation(action);
            if (animation != null) {
                gift.clip(animation);
                clipUntil = now() + 450;
                if (action == GiftAssemblyStep.PLACE_TOY || action == GiftAssemblyStep.FILL_SACK) {
                    toyDropAt = now();
                }
            }
        }
        if (clipUntil <= now()) {
            holdGift();
        }
    }

    void setPressure(double pressure) {
        this.pressure = pressure;
    }

    boolean busy() {
        return now() < clipUntil || now() < releaseAt;
    }

    void previewToy(Toy item) {
        previewToy = item;
        loadToy(item);
    }

    private void loadToy(Toy item) {
        if (item != null && item.getDisplay() != null) {
            toy.load(item.getDisplay().getPath(), item.getDisplay().getTexturePath());
            toy.clip(item.getDisplay().getAnimation());
        }
    }

    void moveToy(double x, double y, double z) {
        toyDragging = true;
        toyX = x;
        toyY = y;
        toyZ = z;
    }

    void resetToy() {
        toyDragging = false;
        toyX = TOY_SOURCE_X;
        toyY = toyZ = 0;
    }

    void moveBox(double x, double z) {
        boxX = x;
        boxZ = z;
    }

    double boxX() {
        return boxX;
    }

    double boxZ() {
        return boxZ;
    }

    void twist(boolean left, double progress) {
        int percent = Math.max(0, Math.min(100, (int) Math.round(progress * 20) * 5));
        gift.sample(String.format(Locale.ROOT, left ? "twist_left_%03d" : "twist_right_%03d", percent), 0);
    }

    private void holdGift() {
        gift.clip(nextHold);
    }

    private double tableY() {

        return getSizeY() * (payload.getSelectedWrapping() == GiftWrapping.PRESS
                && payload.getStage() != GiftCraftStage.COMPONENTS ? .61 : .43);
    }

    private double sceneScale() {
        boolean pressAssembly = payload.getSelectedWrapping() == GiftWrapping.PRESS
                && payload.getStage() == GiftCraftStage.ASSEMBLY;
        return payload.getAssembly().getModelScale() * (pressAssembly ? .85 : 1);
    }

    V3 project(double x, double y, double z) {
        GiftAssemblySettings s = payload.getAssembly();
        double yaw = Math.toRadians(s.getYaw()), pitch = Math.toRadians(s.getPitch());
        double rx = Math.cos(yaw) * x + Math.sin(yaw) * z;
        double rz = -Math.sin(yaw) * x + Math.cos(yaw) * z;
        return new V3(getSizeX() / 2 + rx * sceneScale(), tableY() + (-y * Math.cos(pitch) - rz * Math.sin(pitch)) * sceneScale());
    }

    V3 ground(double x, double y, double height) {
        GiftAssemblySettings s = payload.getAssembly();
        double yaw = Math.toRadians(s.getYaw()), pitch = Math.toRadians(s.getPitch());
        double a = (x - getSizeX() / 2) / sceneScale();
        double b = ((y - tableY()) / sceneScale() + height * Math.cos(pitch)) / Math.sin(pitch);
        return new V3(Math.cos(yaw) * a + Math.sin(yaw) * b, height, Math.sin(yaw) * a - Math.cos(yaw) * b);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        if (payload == null) {
            return;
        }
        GiftAssemblySettings s = payload.getAssembly();
        long time = now();
        if (clipUntil > 0 && time >= clipUntil) {
            holdGift();
            clipUntil = 0;
        }
        GiftWrapping wrapping = payload.getSelectedWrapping();
        if (wrapping == GiftWrapping.PRESS) {
            if (stampAt > 0) {
                if (time - stampAt >= 500) {
                    gift.clip("hold_ready");
                }
                if (time - stampAt >= 1000) {
                    press.clip("hold_ready");
                    stampAt = 0;
                }
            } else if (time < releaseAt) {
                press.sample("press_release", 1 - releasePressure / 100 * (releaseAt - time) / 400.0);
            } else {
                if (payload.getStage() == GiftCraftStage.ASSEMBLY && payload.getAssemblyPage() == 1) {
                    press.sample("press_work", pressure / 100);
                } else press.clip("hold_ready");
            }
        }
        GlStateManager.pushMatrix();
        try {
            GlStateManager.clear(256);
            GlStateManager.enableRescaleNormal();
            GlStateManager.enableAlpha();
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.translate(getSizeX() / 2, tableY(), 0);
            GlStateManager.scale(sceneScale(), sceneScale(), sceneScale());
            GlStateManager.rotate((float) s.getPitch(), 1, 0, 0);
            GlStateManager.rotate((float) s.getYaw(), 0, 1, 0);
            table.clip("hold_ready");
            draw(table, 0, 0, 0, 1);
            boolean components = payload.getStage() == GiftCraftStage.COMPONENTS;
            if (!components) {
                if (wrapping == GiftWrapping.PRESS) {
                    draw(press, 0, 0, 0, 1);
                }
                draw(gift, wrapping == GiftWrapping.PRESS ? boxX : 0, wrapping == GiftWrapping.PRESS ? 2 : 0, wrapping == GiftWrapping.PRESS ? boxZ : 0, 1);
            }
            boolean visibleToy = components || (wrapping == GiftWrapping.CLASSIC && payload.getCompletedWrappingSteps() < 5)
                    || (wrapping == GiftWrapping.SACK && payload.getCompletedWrappingSteps() < 3)
                    || (wrapping == GiftWrapping.CANDY && payload.getCompletedWrappingSteps() == 0)
                    || (time < clipUntil && ((wrapping == GiftWrapping.CLASSIC && payload.getCompletedWrappingSteps() == 5)
                    || (wrapping == GiftWrapping.SACK && payload.getCompletedWrappingSteps() == 3)
                    || (wrapping == GiftWrapping.CANDY && payload.getCompletedWrappingSteps() == 1)))
                    || (wrapping == GiftWrapping.PRESS && payload.getCompletedWrappingSteps() == 0 && time < clipUntil);
            Toy shownToy = components ? previewToy : payload.getSelectedToy();
            if (shownToy != null && shownToy.getDisplay() != null && visibleToy) {
                ModelDisplay display = shownToy.getDisplay();
                double x = wrapping == GiftWrapping.PRESS ? boxX : 0, y = wrapping == GiftWrapping.SACK || wrapping == GiftWrapping.PRESS ? 2 : 0, z = wrapping == GiftWrapping.PRESS ? boxZ : 0;
                if (components || (payload.getCompletedWrappingSteps() == 0 && (wrapping == GiftWrapping.CLASSIC || wrapping == GiftWrapping.SACK))) {
                    x = toyDragging ? toyX : TOY_SOURCE_X;
                    y = toyDragging ? toyY : 0;
                    z = toyDragging ? toyZ : 0;
                }
                if (toyDropAt > 0 && time - toyDropAt < 350) {
                    double p = (time - toyDropAt) / 350.0;
                    y += (1 - p) * 5;
                }

                boolean outside = components || payload.getCompletedWrappingSteps() == 0
                        && (wrapping == GiftWrapping.CLASSIC || wrapping == GiftWrapping.SACK);
                double scale = (outside ? 14 : 10) / Math.max(1, display.getBaseSize()) * display.getScale();
                GlStateManager.pushMatrix();
                GlStateManager.translate(x, -y, z);
                double[] rotation = display.getRotation();

                if (rotation != null && rotation.length == 3) {
                    GlStateManager.rotate((float) rotation[1], 0, 1, 0);
                }
                draw(toy, 0, 0, 0, scale);
                GlStateManager.popMatrix();
            }
        } finally {
            GlStateManager.disableDepth();
            GlStateManager.disableAlpha();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }
    }

    private void updateAlignmentZone() {
        boolean visible = payload != null && payload.getStage() == GiftCraftStage.ASSEMBLY
                && payload.getSelectedWrapping() == GiftWrapping.PRESS
                && payload.getCompletedWrappingSteps() == 0 && !payload.isPageComplete();
        for (Rectangle edge : alignmentEdges) {
            edge.setEnabled(visible);
        }
        if (!visible) {
            return;
        }

        double tolerance = payload.getAssembly().getAlignTolerance();
        double halfX = 8.35 + tolerance, halfZ = 6.35 + tolerance;
        boolean aligned = GiftAssemblyRecipe.isBoxAligned(boxX, boxZ, tolerance);
        Color color = aligned ? Palette.GREEN_LIGHT : Palette.YELLOW_LIGHT;
        V3[] corners = {
                project(-halfX, 7.6, -halfZ),
                project(halfX, 7.6, -halfZ),
                project(halfX, 7.6, halfZ),
                project(-halfX, 7.6, halfZ)
        };
        for (int i = 0; i < alignmentEdges.length; i++) {
            V3 from = corners[i];
            V3 to = corners[(i + 1) % corners.length];
            double dx = to.getX() - from.getX();
            double dy = to.getY() - from.getY();
            alignmentEdges[i]
                    .setPos(new V3(from.getX(), from.getY(), 1))
                    .setSize(new V3(Math.hypot(dx, dy), 2))
                    .setRotation(new V3(0, 0, Math.toDegrees(Math.atan2(dy, dx))))
                    .setColor(color);
        }
    }

    private void draw(Part part, double x, double y, double z, double scale) {
        if (part.model == null) {
            return;
        }
        GlStateManager.pushMatrix();
        try {
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            GlStateManager.translate(x, -y, z);
            GlStateManager.scale(scale, scale, scale);
            part.model.render(part, Enginex.getRenderPartialTicks());
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }

    private static final class Part implements BedrockRenderController {

        private BedrockModel model;
        private String path, texture, animation = "hold_ready";
        private final UUID renderId = UUID.randomUUID();
        private long sampledTime = -1;

        void load(String path, String texture) {
            this.texture = texture;
            if (!Objects.equals(this.path, path)) {
                this.path = path;
                model = path == null ? null : Enginex.getModelManager().loadModel(path);
            }
        }

        void clip(String value) {
            animation = value == null ? "idle" : value;
            sampledTime = -1;
        }

        void sample(String value, double progress) {
            animation = value;
            long length = model == null ? -1 : model.getAnimationLength(value);
            sampledTime = length <= 0 ? 0 : Math.min(length - 1, Math.round(Math.max(0, Math.min(1, progress)) * length));
        }

        @Override
        public boolean isPause() {
            return sampledTime >= 0;
        }

        @Override
        public boolean isNeedBlend() {
            return sampledTime < 0;
        }

        @Override
        public void pre(BedrockRenderContext context) {
            if (sampledTime >= 0) {
                context.setAnimationTime(sampledTime);
            }
        }

        @Override
        public UUID getRenderId() {
            return renderId;
        }

        @Override
        public String getAnimation(Set<String> animations) {
            return animations.contains(animation) ? animation : animations.contains("hold_ready") ? "hold_ready" : "idle";
        }

        @Override
        public String getForceTexture() {
            return texture;
        }

    }

}
