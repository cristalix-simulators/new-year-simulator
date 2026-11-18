package dev.jhonnik.newyear.fortune;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearSound;
import gg.cristalix.enginex.sound.SoundPlayer;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.jhonnik.newyear.ui.FeatureMenu;
import dev.matswuuu.simulator.element.LoadingContainer;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.texture.DynamicTexture;
import dev.xdark.clientapi.texture.RenderEngine;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.*;
import java.util.function.BooleanSupplier;

public final class FortuneWheelPage extends LoadingContainer {
    private static final String RESULT_SOUND = NewYearSound.UPGRADER_SUCCESS;

    private final FeatureMenu menu;
    private final FortuneWheelManager manager;
    private final Button hourly = button(NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_HOURLY, 208);
    private final Button daily = button(NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_DAILY, 208);
    private final Button spin = button(NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_SPIN_FREE, 256);
    private final Text title = centered("", 1.16).setFont(Font.MINECRAFT_FIVE);
    private final Text status = centered("", 0.75);
    private final Text cooldown = centered("", 0.75);
    private final WheelElement wheel = new WheelElement(this::isVisiblePage);

    private String selected = "hourly";
    private FortuneWheelPayload payload;
    private long receivedAt;
    private long remainingAtReceive;
    private boolean busy;

    public FortuneWheelPage(FeatureMenu menu, FortuneWheelManager manager) {
        this.menu = menu;
        setSize(new V3(688, 476));
        this.manager = manager;
        setLoadingEnabled(false);

        title.setColor(NewYearMenuTheme.TITLE);
        cooldown.setColor(NewYearMenuTheme.MUTED);
        spin.setButtonColor(NewYearMenuTheme.PRIMARY);

        addChild(hourly, daily, title, wheel, status, cooldown, spin);

        hourly.registerEvent(ButtonLeftActionEvent.class, event -> select("hourly"));
        daily.registerEvent(ButtonLeftActionEvent.class, event -> select("daily"));
        spin.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (busy) {
                return;
            }
            if (payload == null) {
                manager.refresh(selected);
            } else {
                manager.spin(selected);
            }
        });

        registerEvent(PreTransformEvent.class, event -> updateLayout());
        updateTabs();
        tick();
    }

    public void open() {
        setEnabled(true);
        updateLayout();
        manager.refresh(selected);
    }

    public boolean isVisiblePage() {
        return Enginex.getCurrentScreen() == menu;
    }

    public String getSelected() {
        return selected;
    }

    private void updateLayout() {
        double width = getSizeX() > 0 ? getSizeX() : 688;
        double height = getSizeY() > 0 ? getSizeY() : 476;
        double centerX = width / 2;

        double tabWidth = Math.max(1, Math.min(208, (width - 40) / 2));
        hourly.setSize(new V3(tabWidth, 34));
        daily.setSize(new V3(tabWidth, 34));
        hourly.setPos(new V3(centerX - tabWidth - 6, 8));
        daily.setPos(new V3(centerX + 6, 8));

        title.setPos(new V3(centerX, 64));

        double buttonWidth = Math.max(1, Math.min(256, width - 32));
        double buttonY = height - 44;
        double statusY = buttonY - 36;
        double wheelTop = 88;

        double availableWidth = Math.max(1, width - 32);
        double availableHeight = Math.max(1, statusY - 12 - wheelTop);

        double scale = Math.min(1, Math.min(availableWidth / WheelElement.SIZE, availableHeight / WheelElement.SIZE));

        if (scale >= 0.5) {
            scale = Math.floor(scale * 2) / 2;
        }

        double displayedSize = WheelElement.SIZE * scale;

        wheel.setScale(scale);
        wheel.setPos(new V3(Math.rint(centerX), Math.rint(wheelTop + availableHeight / 2)));
        wheel.setEnabled(payload != null && displayedSize >= 1);

        status.setPos(new V3(centerX, statusY));
        cooldown.setPos(new V3(centerX, buttonY - 15));

        spin.setSize(new V3(buttonWidth, 34));
        spin.setPos(new V3(centerX - buttonWidth / 2, buttonY));

        double textWidth = Math.max(1, width - 32);
        title.setClientAutoSkip(textWidth / 1.16);
        status.setClientAutoSkip(textWidth / 0.75);
        cooldown.setClientAutoSkip(textWidth / 0.65);
    }

    private void select(String id) {
        if (busy || selected.equals(id)) {
            return;
        }
        selected = id;
        payload = null;

        wheel.clear();
        status.setValue("");
        cooldown.setValue("");

        updateTabs();
        manager.refresh(selected);
    }

    private void updateTabs() {
        hourly.setButtonColor(selected.equals("hourly") ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);
        daily.setButtonColor(selected.equals("daily") ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
        hourly.setActiveInstant(!busy);
        daily.setActiveInstant(!busy);
        tick();
    }

    public void apply(FortuneWheelPayload payload) {
        this.payload = payload;
        receivedAt = System.nanoTime();
        remainingAtReceive = Math.max(0, payload.getNextAvailableAt() - payload.getServerTime());

        title.setValue(payload.getTitle() == null ? NewYearI18n.FORTUNE_FORTUNE_WHEEL_MANAGER_TITLE : payload.getTitle());
        status.setValue("");

        wheel.setSections(payload.getSections());
        updateLayout();
        tick();
    }

    public void startSpin(FortuneWheelPayload payload) {
        apply(payload);
        setBusy(true);
        wheel.spin(payload.getWinnerId(), payload.getDurationMillis());
    }

    public void finishSpin(FortuneWheelPayload payload) {
        wheel.finish(payload.getWinnerId());
        setBusy(false);

        FortuneWheelPayload.Section winner = wheel.findSection(payload.getWinnerId());
        if (winner == null) {
            status.setValue(NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_RESULT_FAILED);
            return;
        }

        status.setValue(SimulatorI18n.of(NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_RECEIVED, winner.getTitle()));
        if (isVisiblePage()) {
            SoundPlayer.play(RESULT_SOUND, 0.4f, 1.0f);
        }
    }

    public void showError(String message) {
        setBusy(false);
        status.setValue("§c" + TextUtil.getLocalizedText(message));
    }

    public void tick() {
        long remaining = 0;
        if (payload != null) {
            long elapsedMillis = (System.nanoTime() - receivedAt) / 1_000_000L;
            remaining = Math.max(0, remainingAtReceive - elapsedMillis);
        }

        if (remaining > 0) {
            long seconds = (remaining + 999) / 1000;
            cooldown.setValue(SimulatorI18n.of(NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_AVAILABLE_IN, String.format(Locale.ROOT, "%02d", seconds / 3600), String.format(Locale.ROOT, "%02d", seconds / 60 % 60), String.format(Locale.ROOT, "%02d", seconds % 60)));
        } else {
            cooldown.setValue(payload == null ? "" : NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_FREE_SPIN_AVAILABLE);
        }

        if (busy) {
            spin.setActiveInstant(false);
            spin.setText(wheel.isSpinning() ? NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_SPINNING : NewYearI18n.COMMON_LOADING);
            return;
        }

        if (payload == null) {
            spin.setText(NewYearI18n.COMMON_REFRESH);
            spin.setActiveInstant(true);
            return;
        }

        spin.setText(remaining == 0 ? NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_SPIN_FREE : NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_SPIN_USED);
        spin.setActiveInstant(remaining == 0 && wheel.hasSections());
    }

    public void resetSession() {
        payload = null;
        busy = false;
        receivedAt = 0;
        remainingAtReceive = 0;

        wheel.clear();
        title.setValue("");
        status.setValue("");
        cooldown.setValue("");

        updateTabs();
        setBusy(false);
    }

    private static Button button(String text, double width) {
        return new Button(text).setSize(new V3(width, 34)).setButtonColor(NewYearMenuTheme.NEUTRAL);
    }

    private static Text centered(String value, double scale) {
        return new Text(value).setOrigin(Relative.CENTER).setScale(scale).setInteractive(false);
    }

    private static final class WheelElement extends Container {
        private static final double SIZE = 288;
        private static final double CENTER = SIZE / 2;
        private static final double ICON_RADIUS = 94;
        private static final int PIXELS = 144;
        private static final double PIXEL_CENTER = PIXELS / 2.0;
        private static final int[] SECTOR_COLORS = {
            0xFF22364F, 0xFF293954, 0xFF243E58, 0xFF283650
        };
        private static final int DIVIDER = 0xFF46617C;
        private static final int WINNER_COLOR = 0xFF3F91AC;
        private static final String TICK_SOUND = NewYearSound.UPGRADER_TICK;

        private final BooleanSupplier visible;
        private final ResourceLocation faceLocation;
        private final ResourceLocation frameLocation;
        private final Image face = new Image().setSize(new V3(SIZE, SIZE)).setOriginAndAlign(Relative.CENTER).setInteractive(false).setEnabled(false);
        private final Image frame = new Image().setSize(new V3(SIZE, SIZE)).setOriginAndAlign(Relative.CENTER).setInteractive(false).setEnabled(false);
        private final List<FortuneWheelPayload.Section> sections = new ArrayList<>();
        private final List<Container> icons = new ArrayList<>();
        private final double[] bearings = new double[PIXELS * PIXELS];
        private final double[] radii = new double[PIXELS * PIXELS];

        private DynamicTexture faceTexture;
        private boolean frameLoaded;
        private boolean spinning;
        private int highlighted = -1;
        private double angle;
        private double targetAngle;
        private long lastTickAt;

        private WheelElement(BooleanSupplier visible) {
            this.visible = visible;
            String suffix = UUID.randomUUID().toString();
            faceLocation = ResourceLocation.of("newyear", "generated/ice-wheel-face-" + suffix);
            frameLocation = ResourceLocation.of("newyear", "generated/ice-wheel-frame-" + suffix);

            setSize(new V3(SIZE, SIZE));
            setOrigin(Relative.CENTER);
            Arrays.fill(bearings, -1);

            for (int y = 0; y < PIXELS; y++) {
                for (int x = 0; x < PIXELS; x++) {
                    int index = y * PIXELS + x;
                    double dx = x + 0.5 - PIXEL_CENTER;
                    double dy = y + 0.5 - PIXEL_CENTER;
                    double radius = Math.hypot(dx, dy);

                    if (radius > 65) {
                        continue;
                    }

                    radii[index] = radius;
                    bearings[index] = normalize(Math.toDegrees(Math.atan2(dy, dx)) + 90);
                }
            }

            addChild(face, frame);
        }

        private boolean isSpinning() {
            return spinning;
        }

        private boolean hasSections() {
            return sections.size() >= 2;
        }

        private void setSections(List<FortuneWheelPayload.Section> updated) {
            clear();

            if (updated == null || updated.size() < 2) {
                return;
            }

            sections.addAll(updated);
            faceTexture = upload(faceLocation, new int[PIXELS * PIXELS]);
            upload(frameLocation, createFrame());
            frameLoaded = true;

            face.setTexture(faceLocation);
            face.setEnabled(true);
            frame.setTexture(frameLocation);
            frame.setEnabled(true);

            double totalWeight = 0;
            for (FortuneWheelPayload.Section section : sections) {
                totalWeight += Math.max(0, section.getWeight());
            }

            double chord = 2 * ICON_RADIUS * Math.sin(Math.PI / sections.size());
            double iconSize = Math.max(16, Math.min(40, Math.floor((chord - 10) / 2) * 2));

            removeChild(frame);

            for (FortuneWheelPayload.Section section : sections) {
                Container icon = new Container().setSize(new V3(iconSize, iconSize)).setOrigin(Relative.CENTER);

                if (section.getDisplay() != null) {
                    CompoundDisplay display = new CompoundDisplay()
                            .setSize(new V3(iconSize, iconSize))
                            .setOriginAndAlign(Relative.CENTER)
                            .setInteractive(false)
                            .apply(section.getDisplay());
                    icon.addChild(display);
                } else {
                    icon.addChild(new Text("?")
                            .setOriginAndAlign(Relative.CENTER)
                            .setColor(Palette.CYAN_LIGHT)
                            .setScale(1.2)
                            .setInteractive(false));
                }

                double chance = totalWeight > 0 ? Math.max(0, section.getWeight()) / totalWeight * 100 : 0;
                NewYearTooltips.content(
                        icon,
                        section.getTitle(),
                        Collections.singletonList(
                                SimulatorI18n.of(NewYearI18n.FORTUNE_FORTUNE_WHEEL_PAGE_CHANCE, String.format(Locale.ROOT,"%.1f%%",chance))
                        ),
                        NewYearTooltips.Style.CHRISTMAS_3
                );

                icons.add(icon);
                addChild(icon);
            }

            addChild(frame);
            setAngle(0, false);
        }

        private void spin(String winnerId, long durationMillis) {
            int winner = findIndex(winnerId);

            if (winner < 0 || !hasSections()) {
                return;
            }

            Animation.stop(this, "fortuneSpin");
            Animation.stop(this, "fortuneReward");

            highlighted = -1;

            for (Container icon : icons) {
                icon.setScale(1);
            }

            double sectorAngle = 360.0 / sections.size();
            double desired = normalize(-sectorAngle * (winner + 0.5));
            double start = normalize(angle);

            targetAngle = start + 360 * 5 + normalize(desired - start);
            spinning = true;
            lastTickAt = 0;

            setAngle(start, false);

            Animation.play(
                    this,
                    "fortuneSpin",
                    Math.max(1, durationMillis) / 1000.0,
                    EasingFunc.EASE_OUT_QUINT,
                    (element, progress) -> setAngle(start + (targetAngle - start) * progress, true)
            );
        }

        private void finish(String winnerId) {
            Animation.stop(this, "fortuneSpin");
            spinning = false;

            int winner = findIndex(winnerId);

            if (winner < 0 || !hasSections()) {
                return;
            }

            double sectorAngle = 360.0 / sections.size();
            double finalAngle = normalize(-sectorAngle * (winner + 0.5));

            highlighted = winner;
            setAngle(finalAngle, false);

            Container icon = icons.get(winner);

            Animation.stop(this, "fortuneReward");

            Animation.play(
                    this,
                    "fortuneReward",
                    0.55,
                    EasingFunc.EASE_OUT_CUBIC,
                    (element, progress) -> icon.setScale(1 + Math.sin(Math.PI * progress) * 0.16)
            );
        }

        private FortuneWheelPayload.Section findSection(String id) {
            int index = findIndex(id);
            return index < 0 ? null : sections.get(index);
        }

        private int findIndex(String id) {
            if (id == null) {
                return - 1;
            }

            for (int i = 0; i < sections.size(); i++) {
                if (id.equals(sections.get(i).getId())) {
                    return i;
                }
            }

            return - 1;
        }

        private void setAngle(double updated, boolean playSound) {
            if (!hasSections()) {
                angle = updated;
                return;
            }

            double sectorAngle = 360.0 / sections.size();

            if (spinning && playSound && updated > angle && visible.getAsBoolean()) {

                long previousBoundary = (long) Math.floor(angle / sectorAngle);

                long currentBoundary = (long) Math.floor(updated / sectorAngle);

                for (long boundary = previousBoundary;
                    boundary < currentBoundary;
                    boundary++) {
                    SoundPlayer.play(TICK_SOUND, 0.3f, 1.0f);
                }
            }

            angle = updated;
            paintFace();

            for (int i = 0; i < icons.size(); i++) {
                double radians = Math.toRadians(
                        normalize(angle) - 90 + sectorAngle * (i + 0.5)
                );

                icons.get(i).setPos(new V3(
                        Math.rint(CENTER + Math.cos(radians) * ICON_RADIUS),
                        Math.rint(CENTER + Math.sin(radians) * ICON_RADIUS)
                ));
            }
        }

        private void paintFace() {
            if (faceTexture == null || !hasSections()) {
                return;
            }

            int[] pixels = faceTexture.getTextureData();
            double rotation = normalize(angle);
            double sectorAngle = 360.0 / sections.size();

            for (int i = 0; i < bearings.length; i++) {
                if (bearings[i] < 0) {
                    pixels[i] = 0;
                    continue;
                }

                double localAngle = normalize(bearings[i] - rotation);
                int section = Math.min(sections.size() - 1, (int) (localAngle / sectorAngle));
                double within = localAngle - section * sectorAngle;
                double edge = Math.min(within, sectorAngle - within);
                double edgeDistance = radii[i] * Math.sin(Math.toRadians(edge));

                int color = section == highlighted ? WINNER_COLOR : SECTOR_COLORS[section % SECTOR_COLORS.length];
                pixels[i] = edgeDistance < 0.65 ? DIVIDER : color;
            }

            faceTexture.updateDynamicTexture();
        }

        private static int[] createFrame() {
            int[] pixels = new int[PIXELS * PIXELS];

            for (int y = 0; y < PIXELS; y++) {
                for (int x = 0; x < PIXELS; x++) {
                    double dx = x + 0.5 - PIXEL_CENTER;
                    double dy = y + 0.5 - PIXEL_CENTER;
                    double radius = Math.hypot(dx, dy);
                    boolean lightSide = dx + dy < 0;
                    int color = 0;

                    if (radius >= 63 && radius <= 71) {
                        if (radius < 64.5) {
                            color = 0xFF112238;
                        } else if (radius < 66) {
                            color = 0xFF3B7597;
                        } else if (radius < 69) {
                            color = lightSide ? 0xFFB6EEFF : 0xFF65BADC;
                        } else if (radius < 70) {
                            color = lightSide ? 0xFF67BFE0 : 0xFF397494;
                        } else {
                            color = 0xFF15263C;
                        }
                    }

                    if (radius <= 12) {
                        if (radius > 10.5) {
                            color = 0xFF112238;
                        } else if (radius > 8.5) {
                            color = lightSide ? 0xFF91D8EF : 0xFF477FA1;
                        } else {
                            color = 0xFF253F5C;
                        }
                    }

                    pixels[y * PIXELS + x] = color;
                }
            }

            drawCrystal(pixels, 5, 72, 5);
            drawCrystal(pixels, 138, 72, 5);
            drawCrystal(pixels, 72, 138, 5);
            drawSnowflake(pixels, 72, 72);

            for (int y = 0; y <= 15; y++) {
                int halfWidth = (15 - y) / 2;

                for (int x = -halfWidth; x <= halfWidth; x++) {
                    boolean outline = y == 0 || y == 15 || Math.abs(x) == halfWidth;

                    put(
                            pixels,
                            72 + x,
                            2 + y,
                            outline ? 0xFF15344D : x < 0 ? 0xFFE0FAFF : 0xFF78D5F4
                    );
                }
            }

            return pixels;
        }

        private static void drawCrystal(int[] pixels, int centerX, int centerY, int radius) {
            for (int y = -radius; y <= radius; y++) {
                for (int x = -radius; x <= radius; x++) {
                    int distance = Math.abs(x) + Math.abs(y);

                    if (distance > radius) {
                        continue;
                    }

                    int color;
                    if (distance == radius) {
                        color = 0xFF214B6B;
                    } else if (x + y < 0) {
                        color = 0xFFC6F4FF;
                    } else {
                        color = 0xFF68C9EB;
                    }

                    put(pixels, centerX + x, centerY + y, color);
                }
            }
        }

        private static void drawSnowflake(int[] pixels, int centerX, int centerY) {
            int color = 0xFFD4F6FF;

            for (int offset = -6; offset <= 6; offset++) {
                put(pixels, centerX + offset, centerY, color);
                put(pixels, centerX, centerY + offset, color);
            }

            for (int offset = -4; offset <= 4; offset++) {
                put(pixels, centerX + offset, centerY + offset, color);
                put(pixels, centerX + offset, centerY - offset, color);
            }

            for (int direction : new int[]{
                -1, 1
            }) {
                for (int side : new int[]{
                    -1, 1
                }) {
                    put(pixels, centerX + direction * 4, centerY + side, color);
                    put(pixels, centerX + side, centerY + direction * 4, color);
                }
            }
        }

        private static void put(int[] pixels, int x, int y, int color) {
            if (x >= 0 && x < PIXELS && y >= 0 && y < PIXELS) {
                pixels[y * PIXELS + x] = color;
            }
        }

        private static DynamicTexture upload(ResourceLocation location, int[] pixels) {
            RenderEngine engine = Enginex.getClientApi().renderEngine();
            DynamicTexture texture = engine.newDynamicTexture(PIXELS, PIXELS, pixels);

            engine.loadTexture(location, texture);
            engine.bindTexture(texture);
            texture.setBlurMipmap(false, false);

            return texture;
        }

        private void clear() {
            Animation.stop(this, "fortuneSpin");
            Animation.stop(this, "fortuneReward");

            spinning = false;
            highlighted = -1;
            angle = 0;
            targetAngle = 0;
            lastTickAt = 0;

            face.setEnabled(false);
            frame.setEnabled(false);

            for (Container icon : icons) {
                removeChild(icon);
            }

            icons.clear();
            sections.clear();

            RenderEngine engine = Enginex.getClientApi().renderEngine();

            if (faceTexture != null) {
                engine.deleteTexture(faceLocation);
                faceTexture = null;
            }

            if (frameLoaded) {
                engine.deleteTexture(frameLocation);
                frameLoaded = false;
            }
        }

        private static double normalize(double value) {
            return (value % 360 + 360) % 360;
        }
    }
}
