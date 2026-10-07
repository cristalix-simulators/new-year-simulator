package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.Action;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.Request;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.Result;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.View;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.input.AbstractTextInput;
import gg.cristalix.enginex.element.input.Input;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.InputTextUpdateEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.sound.SoundPlayer;
import org.lwjgl.opengl.GL11;

import java.math.BigDecimal;
import java.util.*;

public final class GiftUpgradeMenu extends AbstractMenu {

    private static final int[] PRESETS = {10, 25, 50, 75};

    private static final double WHEEL_SIZE = 296;
    private static final double WHEEL_CENTER = WHEEL_SIZE / 2;
    private static final double RING_RADIUS = 125;

    private static final long INPUT_DELAY = 250_000_000L;
    private static final long RESPONSE_TIMEOUT = 10_000_000_000L;

    private static final double MIN_SPIN_SECONDS = 0.7;
    private static final double STOP_SECONDS = 3.2;

    private static final double SOUND_STEP_DEGREES = 9.0;

    private static final ResourceLocation SPIN_TICK_SOUND =
            ResourceLocation.of("minecraft", "sounds/nye/upgrader_tick.ogg");

    private static final ResourceLocation SUCCESS_SOUND =
            ResourceLocation.of("minecraft", "sounds/nye/upgrader_success.ogg");

    private static final ResourceLocation FAILURE_SOUND =
            ResourceLocation.of("minecraft", "sounds/nye/upgrader_failure.ogg");

    private final Random visualRandom = new Random();

    private final SolidRing ring = new SolidRing();
    private final List<Rectangle> sparkles = new ArrayList<>();
    private final List<Button> giftButtons = new ArrayList<>();

    private final Map<Integer, Button> presetButtons = new LinkedHashMap<>();

    private List<String> renderedInventory = Collections.emptyList();
    private final Map<CompoundDisplay, UUID> renderedDisplays = new IdentityHashMap<>();

    private final CarvedRectangle sourcePanel = panel(320, 554);

    private final CarvedRectangle targetPanel = panel(320, 554).setPos(new V3(688, 0));

    private final CarvedRectangle targetGlow = new CarvedRectangle()
            .setSize(new V3(296, 530))
            .setPos(new V3(12, 12))
            .setCarveSize(3)
            .setColor(Palette.GREEN.clone().setAlpha(0.035))
            .setOutlineColor(Palette.GREEN.clone().setAlpha(0.4))
            .setInteractive(false);

    private final Container wheel = new Container()
            .setSize(new V3(WHEEL_SIZE, WHEEL_SIZE))
            .setPos(new V3(20, 16));

    private final Container needle = new Container()
            .setSize(new V3(WHEEL_SIZE, WHEEL_SIZE))
            .setOriginAndAlign(Relative.CENTER)
            .setInteractive(false);

    private final Text percentText = text("", WHEEL_CENTER, 124).setColor(Palette.GREEN);
    private final Text chanceCaption = text("", WHEEL_CENTER, 167).setColor(MinecraftColor.MINECRAFT_7);
    private final Text multiplierText = text("", WHEEL_CENTER, 195).setColor(MinecraftColor.MINECRAFT_7);

    private final CompoundDisplay sourceDisplay = new CompoundDisplay()
            .setSize(new V3(128, 128))
            .setPos(new V3(96, 42));

    private final Text sourceName = text("", 160, 188);
    private final Text sourcePrice = text("", 160, 216);

    private final Text inventoryTitle = new Text()
            .setPos(new V3(14, 256))
            .setFont(Font.MINECRAFT_FIVE)
            .setColor(MinecraftColor.MINECRAFT_7);

    private final Text emptyInventory = text("Нет подарков", 160, 402).setColor(MinecraftColor.MINECRAFT_7);

    private final VerticalScrollView<GridLayout> inventory =
            new VerticalScrollView<>(GridLayout.class).setSize(new V3(280, 254));

    private final Text targetEmpty = text("Выберите подарок", 160, 277).setColor(MinecraftColor.MINECRAFT_7);
    private final Text targetTitle = text("", 160, 26).setFont(Font.MINECRAFT_FIVE);

    private final CompoundDisplay targetDisplay = new CompoundDisplay()
            .setSize(new V3(184, 184))
            .setPos(new V3(68, 84));

    private final Text targetName = text("", 160, 304);
    private final Text targetPriceLabel = text("Цена после улучшения", 160, 338).setColor(MinecraftColor.MINECRAFT_7);
    private final Text targetPrice = text("", 160, 366).setColor(Palette.GREEN);

    private final Text percentPlaceholder = new Text("Введите шанс от 0.01 до 99.99")
            .setScale(0.8)
            .setColor(MinecraftColor.MINECRAFT_7)
            .setOriginAndAlign(Relative.LEFT)
            .setPos(new V3(14, 0))
            .setInteractive(false);

    private final CarvedRectangle multiplierPlate = new CarvedRectangle()
            .setSize(new V3(252, 52))
            .setPos(new V3(34, 402))
            .setCarveSize(2)
            .setColor(Palette.GREEN.clone().setAlpha(0.08))
            .setOutlineColor(Palette.GREEN.clone().setAlpha(0.25))
            .setInteractive(false);

    private final Text targetMultiplier = text("", 126, 26).setColor(Palette.GREEN);

    private final Input percentInput = new Input()
            .setSize(new V3(296, 40))
            .setPos(new V3(20, 440))
            .setPlaceholder("")
            .setMaxLength(5)
            .setFilter(AbstractTextInput.NUMBERS_FILTER + ".,")
            .setTextColor(Palette.WHITE)
            .setFocusedTextColor(Palette.WHITE)
            .setColor(Palette.GREY_DARK_62);

    private final Text inputHint = text("Ваш шанс успеха", 168, 500).setColor(MinecraftColor.MINECRAFT_7);
    private final Text statusText = text("", 168, 534).setColor(MinecraftColor.MINECRAFT_7);

    private final Button upgradeButton = button("⏫ Улучшить подарок", 296, 44)
            .setPos(new V3(20, 326))
            .setButtonColor(ButtonColor.BLUE);

    private static final Color CHANCE_RED = new Color("#FF4141");
    private static final Color CHANCE_YELLOW = new Color("#FFD32A");
    private static final Color CHANCE_GREEN = new Color("#65ED43");

    private String percentInputValue = "50";

    private final Image resultRays = new Image(SimulatorTexture.SPIN)
            .setSize(new V3(260, 260))
            .setOrigin(Relative.CENTER)
            .setPos(new V3(160, 176))
            .setColor(Palette.WHITE)
            .setInteractive(false)
            .setEnabled(false);

    private final Container failureMark = new Container()
            .setSize(new V3(112, 112))
            .setOrigin(Relative.CENTER)
            .setPos(new V3(160, 210))
            .setInteractive(false)
            .setEnabled(false);

    private View payload;
    private Request pending;
    private View spinResponse;

    private UUID selectedGiftId;

    private Gift spinSource;
    private Gift spinTarget;

    private Gift shownSource;
    private Gift shownTarget;

    private Result displayedResult;

    private double selectedPercent = 50.0;
    private double spinPercent = 50.0;

    private long previewDueAt;
    private long sentAt;
    private long spinStartedAt;
    private long lastFrameAt;
    private long stoppingStartedAt;
    private long resultShownAt;

    private boolean syncingInput;
    private boolean timedOut;
    private boolean spinning;
    private boolean stopping;

    private double needleAngle = 180;
    private double stoppingFrom;
    private double stoppingDistance;

    public GiftUpgradeMenu() {
        inventory.getLayout().setColumns(3).setSpacing(8);
        inventory.getBar().setColor(Palette.GREY_DARK_62);
        inventory.getHandle().setColor(Palette.GREY_62);

        sourcePanel.addChild(
                text("ВАШ ПОДАРОК", 160, 24).setFont(Font.MINECRAFT_FIVE),
                sourceDisplay,
                sourceName,
                sourcePrice,
                new Rectangle()
                        .setSize(new V3(292, 1))
                        .setPos(new V3(14, 240))
                        .setColor(Palette.GREY_62)
                        .setInteractive(false),
                inventoryTitle,
                new Wrapper(inventory).setPos(new V3(14, 284)),
                emptyInventory
        );

        failureMark.addChild(
                new Rectangle()
                        .setSize(new V3(18, 112))
                        .setOriginAndAlign(Relative.CENTER)
                        .setRotation(new V3(0, 0, 45))
                        .setColor(Palette.RED)
                        .setInteractive(false),
                new Rectangle()
                        .setSize(new V3(18, 112))
                        .setOriginAndAlign(Relative.CENTER)
                        .setRotation(new V3(0, 0, -45))
                        .setColor(Palette.RED)
                        .setInteractive(false)
        );
        targetPanel.addChild(targetGlow, resultRays);
        buildSparkles();
        targetPanel.addChild(failureMark);

        multiplierPlate.addChild(targetMultiplier);

        targetPanel.addChild(
                targetEmpty,
                targetTitle,
                targetDisplay,
                targetName,
                targetPriceLabel,
                targetPrice,
                multiplierPlate
        );

        percentInput.addChild(percentPlaceholder);

        buildWheel();

        Container center = new Container()
                .setSize(new V3(336, 554))
                .setPos(new V3(336, 0))
                .addChild(
                        wheel,
                        upgradeButton,
                        percentInput,
                        inputHint,
                        statusText
                );

        for (int i = 0; i < PRESETS.length; i++) {
            final int percent = PRESETS[i];

            Button preset = button(percent + "%", 68, 36).setPos(new V3(20 + i * 76, 386));

            preset.registerEvent(
                    ButtonLeftActionEvent.class,
                    event -> choosePercent(percent)
            );

            NewYearTooltips.text(
                    preset,
                    "Шанс успеха: " + percent + "%\nЦена при успехе: ×" + formatMultiplier(percent)
            );

            presetButtons.put(percent, preset);
            center.addChild(preset);
        }

        percentInput.registerEvent(
                InputTextUpdateEvent.class,
                event -> onPercentInput(event.getText())
        );

        upgradeButton.registerEvent(
                ButtonLeftActionEvent.class,
                event -> startUpgrade()
        );

        NewYearTooltips.item(sourceDisplay, () -> shownSource);
        NewYearTooltips.item(sourceName, () -> shownSource);
        NewYearTooltips.item(targetDisplay, () -> shownTarget);
        NewYearTooltips.item(targetName, () -> shownTarget);

        NewYearTooltips.text(
                percentInput,
                "Введите шанс от 0.01 до 99.99%" + "\nНе более двух знаков после точки"
        );

        NewYearTooltips.text(
                upgradeButton,
                "Улучшить выбранный подарок\nПри успехе цена увеличится\nПри неудаче подарок исчезнет"
        );

        Container body = new Container()
                .setSize(new V3(1008, 554))
                .addChild(sourcePanel, center, targetPanel);

        getRootElement().addChild(body);
        setHeader("Улучшение подарков");
        setFooter(Collections.singletonList("§7При неудаче подарок исчезает"));

        NewYearTooltips.apply(
                getRootElement(),
                NewYearTooltips.Style.CHRISTMAS_5
        );

        getRootElement().registerEvent(
                PreRenderEvent.class,
                event -> updateFrame()
        );

        syncInput(50);
        init();
        renderState();
    }

    @Override
    public String getTutorialId() {
        return "new-year-gift-upgrade";
    }

    private void buildWheel() {
        wheel.addChild(ring);

        for (int i = 0; i < 40; i++) {
            double angle = i * 9.0;
            double radians = Math.toRadians(angle);

            wheel.addChild(new Rectangle()
                    .setSize(new V3(1, i % 5 == 0 ? 8 : 4))
                    .setOrigin(Relative.CENTER)
                    .setPos(new V3(
                            WHEEL_CENTER + Math.sin(radians) * 144,
                            WHEEL_CENTER - Math.cos(radians) * 144
                    ))
                    .setRotation(new V3(0, 0, angle))
                    .setColor(Palette.GREY_62)
                    .setInteractive(false));
        }

        for (int row = 0; row < 7; row++) {
            needle.addChild(new Rectangle()
                    .setSize(new V3(1 + row * 2, 1))
                    .setPos(new V3(WHEEL_CENTER, 13 + row))
                    .setOrigin(Relative.TOP)
                    .setColor(Palette.WHITE)
                    .setInteractive(false));
        }

        needle.addChild(new Rectangle()
                .setSize(new V3(3, 22))
                .setPos(new V3(WHEEL_CENTER, 20))
                .setOrigin(Relative.TOP)
                .setColor(Palette.WHITE)
                .setInteractive(false));

        wheel.addChild(
                percentText,
                chanceCaption,
                multiplierText,
                needle
        );

        setNeedleAngle(180);
    }

    private void buildSparkles() {
        for (int i = 0; i < 6; i++) {
            Rectangle sparkle = new Rectangle()
                    .setSize(new V3(i % 2 == 0 ? 4 : 3, 4))
                    .setRotation(new V3(0, 0, 45))
                    .setOrigin(Relative.CENTER)
                    .setColor(Palette.GREEN)
                    .setInteractive(false)
                    .setEnabled(false);

            sparkles.add(sparkle);
            targetPanel.addChild(sparkle);
        }
    }

    public void openWith(View view) {
        resetAnimation();
        clearResult();

        payload = view;
        pending = null;

        selectedGiftId = view.getSelectedGiftId();
        selectedPercent = clampPercent(view.getPercent());

        timedOut = false;
        previewDueAt = 0;

        syncInput(selectedPercent);
        inventory.setScrollProgress(0);

        rebuildInventory();
        renderState();
        open();
    }

    public void accept(View view) {
        if (payload == null || pending == null
                || !Objects.equals(payload.getSessionId(), view.getSessionId())
                || !Objects.equals(pending.getRequestId(), view.getRequestId())) {
            return;
        }

        Action action = pending.getAction();

        pending = null;
        timedOut = false;

        if (action == Action.UPGRADE
                && (view.getResult() == Result.SUCCESS || view.getResult() == Result.FAILURE)) {
            spinResponse = view;
            renderState();
            return;
        }

        if (action == Action.UPGRADE) {
            resetAnimation();
            clearResult();
        }

        payload = view;

        if (selectedGift() == null) {
            selectedGiftId = null;
            previewDueAt = 0;
        }

        rebuildInventory();
        renderState();
    }

    private void onPercentInput(String value) {
        if (syncingInput || isLocked()) {
            return;
        }

        percentInputValue = value == null ? "" : value;

        clearResult();

        Double percent = readPercent();

        if (percent == null) {
            previewDueAt = 0;
        } else {
            selectedPercent = percent;
            schedulePreview(INPUT_DELAY);
        }

        renderState();
    }

    private void choosePercent(double percent) {
        if (payload == null || isLocked()) {
            return;
        }

        clearResult();

        selectedPercent = clampPercent(percent);
        syncInput(selectedPercent);

        schedulePreview(0);
        renderState();
    }

    private void selectGift(Gift gift) {
        if (payload == null || gift == null || isLocked()) {
            return;
        }

        clearResult();

        selectedGiftId = gift.getId();

        Double percent = readPercent();

        if (percent != null) {
            selectedPercent = percent;
        } else {
            syncInput(selectedPercent);
        }

        schedulePreview(0);
        rebuildInventory();
        renderState();
    }

    private void schedulePreview(long delay) {
        previewDueAt = selectedGift() == null ? 0 : System.nanoTime() + delay;
    }

    private void sendScheduledPreview(long now) {
        if (previewDueAt == 0 || now < previewDueAt || pending != null || isLocked()) {
            return;
        }

        previewDueAt = 0;

        Gift gift = selectedGift();
        Double percent = readPercent();

        if (gift == null || percent == null) {
            renderState();
            return;
        }

        selectedPercent = percent;

        Request request = request(Action.PREVIEW);
        request.setGiftId(gift.getId());
        request.setPercent(percent);

        submit(request);
    }

    private void startUpgrade() {
        if (pending != null || isLocked() || !hasCurrentOffer()) {
            return;
        }

        previewDueAt = 0;
        displayedResult = null;

        spinSource = selectedGift();
        spinTarget = payload.getPreview();
        spinPercent = selectedPercent;

        spinResponse = null;
        spinning = true;
        stopping = false;

        spinStartedAt = System.nanoTime();
        lastFrameAt = spinStartedAt;

        setNeedleAngle(180);
        percentInput.setFocused(false, null);

        Request request = request(Action.UPGRADE);
        request.setGiftId(selectedGiftId);
        request.setOfferId(payload.getOfferId());

        submit(request);
    }

    private void updateFrame() {
        if (payload == null) {
            return;
        }

        long now = System.nanoTime();

        if (pending != null && now - sentAt >= RESPONSE_TIMEOUT) {
            sentAt = now;
            timedOut = true;

            MessageService.get().sendJson(
                    GiftUpgradePayload.REQUEST,
                    pending
            );

            renderState();
        }

        sendScheduledPreview(now);
        updateTargetEffect(now);

        if (!spinning) {
            return;
        }

        double elapsed = (now - spinStartedAt) / 1_000_000_000.0;
        double delta = Math.min(0.1, Math.max(0, (now - lastFrameAt) / 1_000_000_000.0));

        lastFrameAt = now;

        if (!stopping) {
            double acceleration = Math.min(1, elapsed / 0.45);

            advanceNeedle(needleAngle + 540 * acceleration * delta);

            if (spinResponse != null && elapsed >= MIN_SPIN_SECONDS) {
                beginStopping(now);
            }

            return;
        }

        double progress = Math.min(1, (now - stoppingStartedAt) / (STOP_SECONDS * 1_000_000_000.0));
        double eased = 1 - Math.pow(1 - progress, 3);

        advanceNeedle(stoppingFrom + stoppingDistance * eased);

        if (progress >= 1) {
            finishSpin();
        }
    }

    private void updateTargetEffect(long now) {
        updateResultDecoration(now);

        boolean visible = shownTarget != null;
        boolean success = displayedResult == Result.SUCCESS;
        boolean failure = displayedResult == Result.FAILURE;

        targetGlow.setEnabled(visible);

        if (!visible) {
            targetPanel.setPos(new V3(688, 0));

            for (Rectangle sparkle : sparkles) {
                sparkle.setEnabled(false);
            }

            return;
        }

        if (spinning) {
            updateUpgradeEffect(now);
            return;
        }

        double time = now / 1_000_000_000.0;
        double elapsed = resultShownAt == 0 ? 0 : Math.max(0, (now - resultShownAt) / 1_000_000_000.0);

        if (failure) {
            double shakeProgress = Math.min(1, elapsed / 0.45);
            double shake = Math.sin(elapsed * 80) * 5 * (1 - shakeProgress);

            targetPanel.setPos(new V3(688 + shake, 0));

            double flash = Math.max(0, 1 - elapsed / 0.8);

            targetGlow.setColor(Palette.RED.clone().setAlpha(0.035 + flash * 0.12));
            targetGlow.setOutlineColor(Palette.RED.clone().setAlpha(0.5 + flash * 0.5));

            double disappear = Math.min(1, elapsed / 0.65);
            double scale = 1 - disappear * 0.3;

            targetDisplay.setScale(scale);
            targetDisplay.setAlpha(1 - disappear);

            targetDisplay.setPos(new V3(
                    68 + 184 * (1 - scale) / 2,
                    84 + 184 * (1 - scale) / 2
            ));

            targetDisplay.setEnabled(disappear < 1);

            for (Rectangle sparkle : sparkles) {
                sparkle.setEnabled(false);
            }

            return;
        }

        targetPanel.setPos(new V3(688, 0));

        targetDisplay.setEnabled(true);
        targetDisplay.setAlpha(1);
        targetDisplay.setScale(1);

        double pulse = 0.5 + 0.5 * Math.sin(time * 2.2);
        double flash = success ? Math.max(0, 1 - elapsed / 1.1) : 0;

        targetGlow.setColor(Palette.GREEN.clone().setAlpha(0.035 + flash * 0.12));
        targetGlow.setOutlineColor(Palette.GREEN.clone().setAlpha(Math.min(1, 0.3 + pulse * 0.35 + flash * 0.35)));

        targetDisplay.setPos(new V3(68, 84 + Math.sin(time * 1.8) * 2.5));

        for (int i = 0; i < sparkles.size(); i++) {
            Rectangle sparkle = sparkles.get(i);
            sparkle.setEnabled(true);

            if (success && elapsed < 1.2) {
                double progress = Math.min(1, elapsed / 1.2);
                double angle = Math.toRadians(i * 60);
                double radius = 55 + progress * 85;

                sparkle.setPos(new V3(
                        160 + Math.cos(angle) * radius,
                        177 + Math.sin(angle) * radius
                ));

                sparkle.setAlpha(1 - progress);
            } else {
                double phase = (time * 0.22 + i / 6.0) % 1;
                double angle = Math.toRadians(i * 60 + time * 12);

                sparkle.setPos(new V3(
                        160 + Math.cos(angle) * (90 + phase * 12),
                        177 + Math.sin(angle) * 75 - phase * 24
                ));

                sparkle.setAlpha(Math.sin(phase * Math.PI) * 0.7);
            }
        }
    }

    private void updateUpgradeEffect(long now) {
        double elapsed = Math.max(0, (now - spinStartedAt) / 1_000_000_000.0);

        double stopProgress = stopping
                ? Math.min(1, Math.max(0, (now - stoppingStartedAt) / (STOP_SECONDS * 1_000_000_000.0))) : 0;

        double fadeIn = Math.min(1, elapsed / 0.4);

        double intensity = fadeIn * (0.4 + stopProgress * 0.6);

        double pulse = 0.5 + 0.5 * Math.sin(
                elapsed * (6 + stopProgress * 4)
        );

        double shakeX = (
                Math.sin(elapsed * 37)
                        + Math.sin(elapsed * 61) * 0.35
        ) * 2.4 * intensity;

        double shakeY = Math.sin(elapsed * 43) * 1.4 * intensity;

        double scale = 1 + pulse * 0.035 * intensity;

        targetPanel.setPos(new V3(688, 0));

        targetDisplay.setEnabled(true);
        targetDisplay.setAlpha(1);
        targetDisplay.setScale(scale);

        targetDisplay.setPos(new V3(
                68 + 184 * (1 - scale) / 2 + shakeX,
                84 + 184 * (1 - scale) / 2 + shakeY
        ));

        targetGlow.setEnabled(true);

        targetGlow.setColor(Palette.GREEN.clone().setAlpha(0.035 + pulse * 0.065 * intensity));

        targetGlow.setOutlineColor(
                Palette.GREEN.clone().setAlpha(0.4 + pulse * 0.5 * intensity)
        );

        for (int i = 0; i < sparkles.size(); i++) {
            Rectangle sparkle = sparkles.get(i);

            double angle = elapsed * 1.8 + i * Math.PI * 2 / sparkles.size();

            double radius = 92 + Math.sin(elapsed * 3 + i) * 7;

            sparkle.setEnabled(true);

            sparkle.setPos(new V3(
                    160 + Math.cos(angle) * radius,
                    176 + Math.sin(angle) * radius * 0.8
            ));

            sparkle.setAlpha((0.35 + 0.45 * pulse) * fadeIn);
        }
    }

    private void updateResultDecoration(long now) {
        boolean success = displayedResult == Result.SUCCESS;
        boolean failure = displayedResult == Result.FAILURE;

        if (!success && !failure) {
            resultRays.setEnabled(false);
            failureMark.setEnabled(false);
            return;
        }

        double elapsed = Math.max(0, (now - resultShownAt) / 1_000_000_000.0);

        resultRays.setEnabled(true);

        if (success) {
            double appear = Math.min(1, elapsed / 0.3);
            double pulse = 0.5 + 0.5 * Math.sin(elapsed * 2);

            resultRays.setColor(Palette.WHITE);
            resultRays.setPos(new V3(160, 176));
            resultRays.setRotation(new V3(0, 0, elapsed * 16));
            resultRays.setScale(0.9 + appear * 0.1);
            resultRays.setAlpha(appear * (0.3 + pulse * 0.12));

            failureMark.setEnabled(false);
            return;
        }

        double appear = Math.max(0, Math.min(1, (elapsed - 0.3) / 0.35));

        double eased = 1 - Math.pow(1 - appear, 3);

        resultRays.setColor(Palette.RED);
        resultRays.setPos(new V3(160, 210));
        resultRays.setRotation(new V3(0, 0, -elapsed * 8));
        resultRays.setScale(1);
        resultRays.setAlpha(eased * 0.16);

        failureMark.setEnabled(appear > 0);
        failureMark.setAlpha(eased);
        failureMark.setScale(0.75 + eased * 0.25);
    }

    private void beginStopping(long now) {
        stopping = true;
        stoppingStartedAt = now;
        stoppingFrom = needleAngle;

        double winningSize = spinPercent * 3.6;
        double winningStart = 180 - winningSize / 2;

        boolean success = spinResponse.getResult() == Result.SUCCESS;

        double sectorStart = success ? winningStart : winningStart + winningSize;
        double sectorSize = success ? winningSize : 360 - winningSize;

        double target = normalize(sectorStart + sectorSize * (0.08 + visualRandom.nextDouble() * 0.84));
        double forward = normalize(target - normalize(needleAngle));

        stoppingDistance = 720 + forward;
    }

    private void finishSpin() {
        View response = spinResponse;

        spinning = false;
        stopping = false;
        spinResponse = null;

        if (response == null) {
            renderState();
            return;
        }

        payload = response;
        displayedResult = response.getResult();
        resultShownAt = System.nanoTime();

        if (displayedResult == Result.SUCCESS) {
            SoundPlayer.play(SUCCESS_SOUND, 1.0f, 1.0f);
        } else if (displayedResult == Result.FAILURE) {
            SoundPlayer.play(FAILURE_SOUND, 1.0f, 1.0f);
        }

        selectedPercent = spinPercent;
        previewDueAt = 0;

        syncInput(selectedPercent);

        if (selectedGift() == null) {
            selectedGiftId = null;
        }

        rebuildInventory();
        renderState();
    }

    private Request request(Action action) {
        Request request = new Request();
        request.setRequestId(UUID.randomUUID());
        request.setSessionId(payload.getSessionId());
        request.setAction(action);
        return request;
    }

    private void submit(Request request) {
        pending = request;
        sentAt = System.nanoTime();
        timedOut = false;

        renderState();

        MessageService.get().sendJson(
                GiftUpgradePayload.REQUEST,
                request
        );
    }

    private Gift selectedGift() {
        if (payload == null || payload.getGifts() == null) {
            return null;
        }

        for (Gift gift : payload.getGifts()) {
            if (Objects.equals(gift.getId(), selectedGiftId)) {
                return gift;
            }
        }

        return null;
    }

    private boolean isLocked() {
        return spinning || (pending != null && pending.getAction() == Action.UPGRADE);
    }

    private boolean hasCurrentOffer() {
        Double percent = readPercent();

        return payload != null
                && selectedGift() != null
                && payload.getOfferId() != null
                && payload.getPreview() != null
                && Objects.equals(selectedGiftId, payload.getSelectedGiftId())
                && percent != null
                && percent == selectedPercent
                && payload.getPercent() == selectedPercent
                && previewDueAt == 0
                && displayedResult == null;
    }

    private Double readPercent() {
        String value = percentInputValue;

        if (value == null || !value.matches("(?:\\d{1,2}(?:[.,]\\d{0,2})?|[.,]\\d{1,2})")) {
            return null;
        }

        try {
            BigDecimal percent = new BigDecimal(value.replace(',', '.'));

            if (percent.compareTo(new BigDecimal("0.01")) < 0 || percent.compareTo(new BigDecimal("99.99")) > 0) {
                return null;
            }

            return percent.doubleValue();
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void syncInput(double percent) {
        syncingInput = true;

        try {
            percentInputValue = formatPercent(percent);
            percentInput.setText(percentInputValue, false);
        } finally {
            syncingInput = false;
        }
    }

    private static double clampPercent(double percent) {
        if (!Double.isFinite(percent)) {
            return 50.0;
        }

        double limited = Math.max(0.01, Math.min(99.99, percent));

        return Math.round(limited * 100.0) / 100.0;
    }

    private static String formatPercent(double percent) {
        return BigDecimal.valueOf(percent)
                .setScale(2, java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }

    private static String formatMultiplier(double percent) {
        return String.format(Locale.US, "%.2f", 100.0 / percent);
    }

    private void rebuildInventory() {
        List<String> currentInventory = new ArrayList<>();

        if (payload != null && payload.getGifts() != null) {
            for (Gift gift : payload.getGifts()) {
                currentInventory.add(gift.getId() + "|" + gift.getFinalPrice().getFormatted());
            }
        }

        if (renderedInventory.equals(currentInventory) && giftButtons.size() == currentInventory.size()) {

            for (int i = 0; i < giftButtons.size(); i++) {
                Gift gift = payload.getGifts().get(i);

                giftButtons.get(i).setButtonColorInstant(
                        Objects.equals(gift.getId(), selectedGiftId)
                                ? ButtonColor.BLUE
                                : ButtonColor.GRAY_62
                );
            }

            return;
        }

        renderedInventory = currentInventory;

        inventory.getLayout().clearChildren();
        giftButtons.clear();

        if (payload == null || payload.getGifts() == null) {
            return;
        }

        for (Gift gift : payload.getGifts()) {
            CompoundDisplay display = new CompoundDisplay()
                    .setSize(new V3(70, 70))
                    .setPos(new V3(9, 4))
                    .apply(gift);

            Text price = text("", 44, 82);
            fitText(price, gift.getFinalPrice().getFormatted(), 78, 0.82);

            boolean selected = Objects.equals(gift.getId(), selectedGiftId);

            Button slot = new Button()
                    .setSize(new V3(88, 96))
                    .setButtonColor(selected ? ButtonColor.BLUE : ButtonColor.GRAY_62)
                    .addChild(display, price);

            slot.setOutlineGradientHeight(0.6)
                    .setOutlineGradientColor(HasRarityElement.fromRarity(gift.getRarity()));

            slot.registerEvent(
                    ButtonLeftActionEvent.class,
                    event -> selectGift(gift)
            );

            NewYearTooltips.item(slot, gift, NewYearTooltips.Style.CHRISTMAS_5);

            giftButtons.add(slot);
            inventory.getLayout().addChild(slot);
        }
    }

    private void renderState() {
        percentPlaceholder.setEnabled(percentInputValue == null || percentInputValue.isEmpty());

        boolean locked = isLocked();
        boolean showResult = spinning || displayedResult != null;

        Double enteredPercent = readPercent();

        shownSource = showResult ? spinSource : selectedGift();

        shownTarget = showResult
                ? spinTarget
                : enteredPercent != null
                ? createLocalPreview(selectedGift(), enteredPercent)
                : null;

        showGift(sourceDisplay, shownSource);
        showGift(targetDisplay, shownTarget);

        fitText(sourceName, shownSource == null ? "Выберите подарок" : shownSource.getDisplayName(), 286, 1);
        fitText(sourcePrice, shownSource == null ? "" : shownSource.getFinalPrice().getFormatted(), 286, 1.1);

        sourcePanel.setOutlineColor(
                shownSource == null
                        ? Palette.getOutlineColor(BACKGROUND_COLOR)
                        : HasRarityElement.fromRarity(shownSource.getRarity())
        );

        int count = payload == null || payload.getGifts() == null ? 0 : payload.getGifts().size();

        inventoryTitle.setValue("Ваши подарки (" + count + ")");
        emptyInventory.setEnabled(count == 0);

        renderTarget();
        renderWheel(enteredPercent);

        upgradeButton.setText(spinning ? "Улучшение..." : "⏫ Улучшить подарок");
        upgradeButton.setActiveInstant(pending == null && !locked && hasCurrentOffer());

        percentInput.setInteractive(!locked);

        for (Button slot : giftButtons) {
            slot.setActiveInstant(!locked);
        }

        double displayedPercent = showResult ? spinPercent : selectedPercent;

        for (Map.Entry<Integer, Button> entry : presetButtons.entrySet()) {
            entry.getValue().setActiveInstant(payload != null && !locked);
            entry.getValue().setButtonColorInstant(
                    enteredPercent != null && entry.getKey() == displayedPercent
                            ? ButtonColor.BLUE
                            : ButtonColor.GRAY_62
            );
        }

        String status = "";
        boolean error = false;

        if (pending != null && timedOut) {
            status = "Ответ задержался. Повторяем запрос...";
        } else if (enteredPercent == null) {
            status = "Укажите шанс от 0.01 до 99.99%";
            error = true;
        } else if (payload != null && payload.getResult() == Result.ERROR && pending == null && previewDueAt == 0) {
            status = payload.getMessage();
            error = true;
        }

        fitText(statusText, status, 296, 0.9);
        statusText.setColor(error ? Palette.RED : MinecraftColor.MINECRAFT_7);
    }

    private static Gift createLocalPreview(Gift source, double percent) {
        if (source == null || source.getPrice() == null) {
            return null;
        }
        Gift preview = new Gift();
        preview.setId(source.getId());
        preview.setName(source.getName());
        preview.setDisplayName(source.getDisplayName());
        preview.setDescription(source.getDescription());
        preview.setDisplay(source.getDisplay());
        preview.setRarity(source.getRarity());
        preview.setPrice(source.getPrice().copy().multiply(100.0 / percent));
        preview.setPriceBonus(source.getPriceBonus());
        preview.setLevel(source.getLevel());
        preview.setToyCondition(source.getToyCondition());
        preview.setToyWeight(source.getToyWeight());
        return preview;
    }
    private void renderTarget() {
        if (displayedResult == Result.FAILURE) {
            targetEmpty.setPos(new V3(160, 316));
            targetEmpty.setEnabled(true);
            targetEmpty.setColor(Palette.RED);

            fitText(
                    targetEmpty,
                    "НЕУДАЧА",
                    286,
                    1.6
            );

            targetTitle.setEnabled(false);
            targetName.setEnabled(false);
            targetPriceLabel.setEnabled(false);
            targetPrice.setEnabled(false);
            multiplierPlate.setEnabled(false);

            targetPanel.setOutlineColor(Palette.RED);

            return;
        }

        targetEmpty.setPos(new V3(160, 277));
        targetEmpty.setColor(MinecraftColor.MINECRAFT_7);

        boolean visible = shownTarget != null;
        targetEmpty.setEnabled(!visible);
        targetTitle.setEnabled(visible);
        targetDisplay.setEnabled(visible);
        targetName.setEnabled(visible);
        targetPriceLabel.setEnabled(visible);
        targetPrice.setEnabled(visible);
        multiplierPlate.setEnabled(visible);

        if (!visible) {
            fitText(
                    targetEmpty,
                    shownSource == null
                            ? "Выберите подарок" : readPercent() == null ? "Укажите шанс улучшения" : "Подготавливаем улучшение...",
                    286,
                    1
            );

            targetGlow.setEnabled(false);

            for (Rectangle sparkle : sparkles) {
                sparkle.setEnabled(false);
            }

            targetPanel.setOutlineColor(Palette.getOutlineColor(BACKGROUND_COLOR));
            return;
        }

        boolean success = displayedResult == Result.SUCCESS;
        boolean failure = displayedResult == Result.FAILURE;
        double percent = spinning || displayedResult != null ? spinPercent : selectedPercent;

        fitText(
                targetTitle,
                success
                        ? "УСПЕХ!"
                        : failure
                        ? "НЕУДАЧА"
                        : "ПОСЛЕ УЛУЧШЕНИЯ",
                286,
                1.15
        );

        targetTitle.setColor(failure ? Palette.RED : success ? Palette.GREEN : Palette.WHITE);

        fitText(
                targetName,
                shownTarget.getDisplayName(),
                286,
                1.05
        );

        fitText(
                targetPrice,
                shownTarget.getFinalPrice().getFormatted(),
                286,
                1.4
        );

        fitText(
                targetMultiplier,
                "Цена ×" + formatMultiplier(percent),
                228,
                1.2
        );

        targetPrice.setColor(failure ? MinecraftColor.MINECRAFT_7 : Palette.GREEN);

        targetPanel.setOutlineColor(failure ? Palette.RED : Palette.GREEN);

        multiplierPlate.setColor((failure ? Palette.RED : Palette.GREEN).clone().setAlpha(0.08));

        multiplierPlate.setOutlineColor((failure ? Palette.RED : Palette.GREEN).clone().setAlpha(0.25));

        targetMultiplier.setColor(failure ? Palette.RED : Palette.GREEN);

        targetPriceLabel.setEnabled(!failure);
        targetPrice.setEnabled(!failure);
        multiplierPlate.setEnabled(!failure);
    }

    private void renderWheel(Double enteredPercent) {
        boolean showResult = spinning || displayedResult != null;
        double percent = showResult ? spinPercent : selectedPercent;
        boolean valid = showResult || enteredPercent != null;
        fitText(
                percentText,
                valid ? formatPercent(percent) + "%" : "—",
                190,
                2.6
        );
        percentText.setColor(
                displayedResult == Result.FAILURE ? CHANCE_RED : valid ? chanceColor(percent / 100.0) : Palette.GREY_62
        );
        String caption;
        if (spinning) {
            caption = "УЛУЧШЕНИЕ...";
        } else if (displayedResult == Result.SUCCESS) {
            caption = "УСПЕХ!";
        } else if (displayedResult == Result.FAILURE) {
            caption = "НЕУДАЧА";
        } else if (!valid) {
            caption = "УКАЖИТЕ ШАНС";
        } else {
            caption = percent <= 25 ? "НИЗКИЙ ШАНС" : percent <= 60 ? "СРЕДНИЙ ШАНС" : "ВЫСОКИЙ ШАНС";
        }
        fitText(chanceCaption, caption, 196, 0.95);
        chanceCaption.setColor(displayedResult == Result.FAILURE ? Palette.RED : displayedResult == Result.SUCCESS ? Palette.GREEN : MinecraftColor.MINECRAFT_7);
        fitText(multiplierText, valid ? "Цена ×" + formatMultiplier(percent) : "", 196, 0.95);
        paintRing(valid ? percent : 0);
    }

    private void paintRing(double percent) {
        ring.setPercent(percent);
    }

    private void setNeedleAngle(double angle) {
        needleAngle = angle;
        needle.setRotation(new V3(0, 0, normalize(angle)));
    }

    private void advanceNeedle(double angle) {
        double previousAngle = needleAngle;

        setNeedleAngle(angle);

        if (!spinning || angle <= previousAngle) {
            return;
        }

        long previousDivision = (long) Math.floor(previousAngle / SOUND_STEP_DEGREES);

        long currentDivision = (long) Math.floor(angle / SOUND_STEP_DEGREES);

        if (currentDivision > previousDivision) {
            SoundPlayer.play(SPIN_TICK_SOUND, 0.6f, 1.0f);
        }
    }

    private static Color chanceColor(double progress) {
        double value = Math.max(0, Math.min(1, progress));

        if (value <= 0.5) {
            return CHANCE_RED.lerpRGB(CHANCE_YELLOW, value * 2);
        }

        return CHANCE_YELLOW.lerpRGB(CHANCE_GREEN, (value - 0.5) * 2);
    }

    private void clearResult() {
        displayedResult = null;
        spinSource = null;
        spinTarget = null;
        setNeedleAngle(180);
        resultShownAt = 0;
        targetPanel.setPos(new V3(688, 0));
        targetDisplay.setAlpha(1);
        targetDisplay.setScale(1);
        targetDisplay.setPos(new V3(68, 84));
        resultRays.setEnabled(false);
        failureMark.setEnabled(false);
        targetEmpty.setPos(new V3(160, 277));
    }

    private void resetAnimation() {
        spinning = false;
        stopping = false;
        spinResponse = null;
        lastFrameAt = 0;
        setNeedleAngle(180);
    }

    private void showGift(CompoundDisplay display, Gift gift) {
        if (gift == null) {
            if (renderedDisplays.containsKey(display)) {
                display.reset();
                renderedDisplays.remove(display);
            }
            display.setEnabled(false);
            return;
        }
        UUID renderedId = renderedDisplays.get(display);
        if (!Objects.equals(renderedId, gift.getId())) {
            display.reset();
            display.apply(gift);
            renderedDisplays.put(display, gift.getId());
        }
        display.setEnabled(true);
    }

    private static void fitText(Text text, String value, double maxWidth, double preferredScale) {
        String singleLine = value == null ? "" : value.replace('\n', ' ').replace('\r', ' ');
        text.setScale(1);
        text.setValue(singleLine);
        double width = text.getSize().getX();
        double scale = width <= 0 ? preferredScale : Math.min(preferredScale, maxWidth / width);
        text.setScale(scale);
    }

    private static double normalize(double angle) {
        return (angle % 360 + 360) % 360;
    }

    private static Text text(String value, double x, double y) {
        return new Text(value).setOrigin(Relative.CENTER).setPos(new V3(x, y));
    }

    private static Button button(String value, double width, double height) {
        return new Button().setText(value).setSize(new V3(width, height)).setButtonColor(ButtonColor.GRAY_62);
    }

    private static CarvedRectangle panel(double width, double height) {
        return new CarvedRectangle().setSize(new V3(width, height)).setColor(BACKGROUND_COLOR).setOutlineColor(Palette.getOutlineColor(BACKGROUND_COLOR)).setCarveSize(2);
    }

    @Override
    public void close() {
        if (payload != null) {
            MessageService.get().sendJson(GiftUpgradePayload.REQUEST, request(Action.CLOSE));
        }
        resetAnimation();
        clearResult();
        payload = null;
        pending = null;
        selectedGiftId = null;
        shownSource = null;
        shownTarget = null;
        previewDueAt = 0;
        timedOut = false;
        super.close();
    }

    private static final class SolidRing extends Rectangle {
        private static final double HALF_THICKNESS = 9;
        private double percent;

        private SolidRing() {
            setSize(new V3(WHEEL_SIZE, WHEEL_SIZE));
            setInteractive(false);
        }

        private void setPercent(double percent) {
            this.percent = Math.max(0, Math.min(100, percent));
        }

        @Override
        public void render(double partialTicks, double mouseX, double mouseY) {
            double alpha = getAbsoluteAlpha();
            if (alpha <= 0) {
                return;
            }
            double winningSize = percent * 3.6;
            double winningStart = 180 - winningSize / 2;
            int previousShadeModel = GL11.glGetInteger(GL11.GL_SHADE_MODEL);

            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableTexture2D();
            GlStateManager.shadeModel(GL11.GL_SMOOTH);

            try {
                Tessellator tessellator = Enginex.getClientApi().tessellator();
                BufferBuilder buffer = tessellator.getBufferBuilder();
                buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
                appendArc(buffer, winningStart + winningSize, 360 - winningSize, Palette.GREY_DARK_62, alpha);
                appendChanceArc(buffer, winningStart, winningSize, alpha);
                tessellator.draw();
            } finally {
                GlStateManager.enableTexture2D();
                GlStateManager.disableBlend();
                GlStateManager.color(1, 1, 1, 1);
                GlStateManager.shadeModel(previousShadeModel);
            }
        }

        private static void appendArc(BufferBuilder buffer, double startDegrees, double sweepDegrees, Color color, double alpha) {
            if (sweepDegrees <= 0) {
                return;
            }
            int steps = Math.max(1, (int) Math.ceil(sweepDegrees));
            double innerRadius = RING_RADIUS - HALF_THICKNESS;
            double outerRadius = RING_RADIUS + HALF_THICKNESS;
            int red = color.getIntR();
            int green = color.getIntG();
            int blue = color.getIntB();
            int opacity = (int) Math.round(color.getIntAlpha() * Math.max(0, Math.min(1, alpha)));
            for (int i = 0; i < steps; i++) {
                double from = Math.toRadians(startDegrees + sweepDegrees * i / steps);
                double to = Math.toRadians(startDegrees + sweepDegrees * (i + 1) / steps);
                vertex(buffer, from, innerRadius, red, green, blue, opacity);
                vertex(buffer, to, innerRadius, red, green, blue, opacity);
                vertex(buffer, to, outerRadius, red, green, blue, opacity);
                vertex(buffer, from, outerRadius, red, green, blue, opacity);
            }
        }

        private static void appendChanceArc(
                BufferBuilder buffer,
                double startDegrees,
                double sweepDegrees,
                double alpha
        ) {
            if (sweepDegrees <= 0) {
                return;
            }

            int steps = Math.max(1, (int) Math.ceil(sweepDegrees));

            double innerRadius = RING_RADIUS - HALF_THICKNESS;
            double outerRadius = RING_RADIUS + HALF_THICKNESS;

            for (int i = 0; i < steps; i++) {
                double fromDegrees = startDegrees + sweepDegrees * i / steps;

                double toDegrees = startDegrees + sweepDegrees * (i + 1) / steps;

                Color fromColor = chanceColor(Math.abs(fromDegrees - 180) / 180.0);

                Color toColor = chanceColor(Math.abs(toDegrees - 180) / 180.0);

                double from = Math.toRadians(fromDegrees);
                double to = Math.toRadians(toDegrees);

                gradientVertex(buffer, from, innerRadius, fromColor, alpha);
                gradientVertex(buffer, to, innerRadius, toColor, alpha);
                gradientVertex(buffer, to, outerRadius, toColor, alpha);
                gradientVertex(buffer, from, outerRadius, fromColor, alpha);
            }
        }

        private static void gradientVertex(
                BufferBuilder buffer,
                double angle,
                double radius,
                Color color,
                double alpha
        ) {
            int opacity = (int) Math.round(color.getIntAlpha() * Math.max(0, Math.min(1, alpha)));

            vertex(
                    buffer,
                    angle,
                    radius,
                    color.getIntR(),
                    color.getIntG(),
                    color.getIntB(),
                    opacity
            );
        }

        private static void vertex(BufferBuilder buffer, double angle, double radius, int red, int green, int blue, int alpha) {
            buffer.pos(WHEEL_CENTER + Math.sin(angle) * radius, WHEEL_CENTER - Math.cos(angle) * radius, 0).color(red, green, blue, alpha).endVertex();
        }
    }
}