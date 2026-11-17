package dev.jhonnik.newyear.gift.upgrade;

import gg.cristalix.enginex.util.TextUtil;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.Action;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.Request;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.Result;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.View;
import dev.jhonnik.newyear.NewYearSound;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import gg.cristalix.enginex.sound.SoundPlayer;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.input.AbstractTextInput;
import gg.cristalix.enginex.element.input.Input;
import gg.cristalix.enginex.element.selector.Toggle;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.InputTextUpdateEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.opengl.GL11;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public final class GiftUpgradeMenu extends AbstractMenu {

    private static final int[] PRESETS = {
        10, 25, 50, 75
    };

    private static final double WHEEL_SIZE = 296;
    private static final double WHEEL_CENTER = WHEEL_SIZE / 2;
    private static final double RING_RADIUS = 125;

    private static final long INPUT_DELAY = 250_000_000L;
    private static final long RESPONSE_TIMEOUT = 10_000_000_000L;

    private static final double MIN_SPIN_SECONDS = 0.7;
    private static final double STOP_SECONDS = 3.2;

    private static final double SOUND_STEP_DEGREES = 9.0;

    private static final String SPIN_TICK_SOUND = NewYearSound.UPGRADER_TICK;

    private static final String SUCCESS_SOUND = NewYearSound.UPGRADER_SUCCESS;

    private static final String FAILURE_SOUND = NewYearSound.UPGRADER_FAILURE;


    private final Random visualRandom = new Random();

    private final SolidRing ring = new SolidRing();
    private final List<Rectangle> sparkles = new ArrayList<>();
    private final List<Button> giftButtons = new ArrayList<>();

    private final Map<Integer, Button> presetButtons = new LinkedHashMap<>();

    private List<String> renderedInventory = Collections.emptyList();
    private final Map<CompoundDisplay, UUID> renderedDisplays = new IdentityHashMap<>();

    private final CarvedRectangle sourcePanel = panel(320, 554);

    private final CarvedRectangle targetPanel = panel(320, 554).setPos(new V3(688, 0));

    private final Container wheel = new Container()
            .setSize(new V3(WHEEL_SIZE, WHEEL_SIZE))
            .setPos(new V3(20, 16));

    private final Container needle = new Container()
            .setSize(new V3(WHEEL_SIZE, WHEEL_SIZE))
            .setOriginAndAlign(Relative.CENTER)
            .setInteractive(false);

    private final Text percentText = text("", WHEEL_CENTER, 124).setColor(Palette.GREEN);
    private final Text chanceCaption = text("", WHEEL_CENTER, 167).setColor(NewYearMenuTheme.MUTED);
    private final Text multiplierText = text("", WHEEL_CENTER, 195).setColor(NewYearMenuTheme.MUTED);

    private final CompoundDisplay sourceDisplay = new CompoundDisplay()
            .setSize(new V3(128, 128))
            .setPos(new V3(96, 42));

    private final Text sourceName = text("", 160, 188);
    private final Text sourcePrice = text("", 160, 216);

    private final Text inventoryTitle = new Text()
            .setPos(new V3(14, 256))
            .setFont(Font.MINECRAFT_FIVE)
            .setColor(NewYearMenuTheme.MUTED);

    private final Text emptyInventory = text(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_NO_GIFTS, 160, 402).setColor(NewYearMenuTheme.MUTED);

    private final VerticalScrollView<GridLayout> inventory =
            new VerticalScrollView<>(GridLayout.class).setSize(new V3(280, 254));

    private final Text targetEmpty = text(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_SELECT_GIFT, 160, 277).setColor(NewYearMenuTheme.MUTED);
    private final Text targetTitle = text("", 160, 26)
            .setFont(Font.MINECRAFT_FIVE)
            .setColor(NewYearMenuTheme.TITLE);

    private final CompoundDisplay targetDisplay = new CompoundDisplay()
            .setSize(new V3(184, 184))
            .setPos(new V3(68, 84));

    private final Text targetName = text("", 160, 304);
    private final Text targetPriceLabel = text(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_PRICE_AFTER_UPGRADE, 160, 338).setColor(NewYearMenuTheme.MUTED);
    private final Text targetPrice = text("", 160, 366).setColor(Palette.GREEN);

    private final Text percentPlaceholder = new Text(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_CHANCE_INPUT_PLACEHOLDER)
            .setScale(0.8)
            .setColor(NewYearMenuTheme.MUTED)
            .setOriginAndAlign(Relative.LEFT)
            .setPos(new V3(14, 0))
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
            .setColor(NewYearMenuTheme.CARD);

    private final Text inputHint = text(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_YOUR_CHANCE, 168, 500).setColor(NewYearMenuTheme.MUTED);
    private final Text statusText = text("", 168, 534).setColor(NewYearMenuTheme.MUTED);

    private final Button upgradeButton = button(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_UPGRADE_GIFT_BUTTON, 296, 44)
            .setPos(new V3(20, 326))
            .setButtonColor(NewYearMenuTheme.PRIMARY);

    private final CarvedRectangle protectionPanel = new CarvedRectangle()
            .setSize(new V3(292, 68))
            .setPos(new V3(14, 466))
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.CARD)
            .setOutlineColor(NewYearMenuTheme.BORDER);
    private final Text protectionCount = new Text(SimulatorI18n.of(NewYearI18n.GIFT_PROTECTION_COUNT, 0))
            .setPos(new V3(66, 39))
            .setScale(0.75)
            .setColor(NewYearMenuTheme.MUTED)
            .setInteractive(false);
    private final Toggle protectionToggle = new Toggle() {
        @Override
        public Toggle setStatus(Status status) {
            requestProtection(status == Status.ON);
            return this;
        }
    }
            .setOriginAndAlign(Relative.RIGHT)
            .setPos(new V3(-12, 0));
    private boolean useProtectionCatalyst;
    private final CompoundDisplay protectionIcon = new CompoundDisplay()
            .setOriginAndAlign(Relative.CENTER)
            .setSize(new V3(32, 32))
            .setInteractive(false);
    private TextureDisplay protectionIconDisplay;

    private final GiftUpgradeResultModal resultModal = new GiftUpgradeResultModal(this::resumeAfterResult);
    private final DonateModal catalystPurchaseModal = new DonateModal();

    private static final Color CHANCE_RED = Palette.RED_LIGHT;
    private static final Color CHANCE_YELLOW = Palette.YELLOW_LIGHT;
    private static final Color CHANCE_GREEN = Palette.GREEN_LIGHT;

    private String percentInputValue = "50";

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

    private boolean syncingInput;
    private boolean timedOut;
    private boolean spinning;
    private boolean stopping;

    private double needleAngle = 180;
    private double stoppingFrom;
    private double stoppingDistance;

    public GiftUpgradeMenu() {
        inventory.getLayout().setColumns(3).setSpacing(8);

        sourcePanel.addChild(
                text(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_YOUR_GIFT, 160, 24).setFont(Font.MINECRAFT_FIVE),
                sourceDisplay,
                sourceName,
                sourcePrice,
                new Rectangle()
                        .setSize(new V3(292, 1))
                        .setPos(new V3(14, 240))
                        .setColor(NewYearMenuTheme.MUTED)
                        .setInteractive(false),
                inventoryTitle,
                new Wrapper(inventory).setPos(new V3(14, 284)),
                emptyInventory
        );

        targetMultiplier.setPos(new V3(160, 428));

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

        targetPanel.addChild(
                targetEmpty,
                targetTitle,
                targetDisplay,
                targetName,
                targetPriceLabel,
                targetPrice,
                targetMultiplier,
                protectionPanel
        );

        CarvedRectangle crystalBadge = new CarvedRectangle()
                .setSize(new V3(40, 40))
                .setPos(new V3(12, 14))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.PANEL)
                .setInteractive(false)
                .addChild(protectionIcon);
        protectionPanel.addChild(crystalBadge,
                new Text(NewYearI18n.GIFT_GIFT_PROTECTION)
                        .setPos(new V3(66, 16))
                        .setScale(0.85)
                        .setColor(NewYearMenuTheme.TITLE)
                        .setInteractive(false),
                protectionCount, protectionToggle);
        NewYearTooltips.text(protectionPanel,
                NewYearI18n.GIFT_PROTECTION_TIP);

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
                    SimulatorI18n.of(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_CHANCE_INFO, percent, formatMultiplier(percent))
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
                event -> confirmUpgrade()
        );

        NewYearTooltips.item(sourceDisplay, () -> shownSource);
        NewYearTooltips.item(sourceName, () -> shownSource);
        NewYearTooltips.item(targetDisplay, () -> shownTarget);
        NewYearTooltips.item(targetName, () -> shownTarget);

        NewYearTooltips.text(
                percentInput,
                NewYearI18n.GIFT_GIFT_UPGRADE_MENU_CHANCE_INPUT_TOOLTIP
        );

        NewYearTooltips.text(
                upgradeButton,
                () -> useProtectionCatalyst ? NewYearI18n.GIFT_PROTECTED_UPGRADE_TIP : NewYearI18n.GIFT_GIFT_UPGRADE_MENU_UPGRADE_TOOLTIP
        );

        Container body = new Container()
                .setSize(new V3(1008, 554))
                .addChild(sourcePanel, center, targetPanel);

        getRootElement().addChild(body);
        setHeader(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_TITLE);

        getRootElement().registerEvent(
                PreRenderEvent.class,
                event -> updateFrame()
        );

        syncInput(50);

        addModal(resultModal);
        addModal(catalystPurchaseModal);

        renderState();
        TutorialSequence info = new TutorialSequence("new-year-gift-upgrade");
        addTutorialSequence(info);
        setInfoSequence(info);
    }

    private void buildWheel() {
        wheel.addChild(ring);

        for (int i = 0; i < 40; i++) {
            double angle = i * 9.0;
            double radians = Math.toRadians(angle);
            double radius = SolidRing.polygonRadius(radians, 144);

            wheel.addChild(new Rectangle()
                    .setSize(new V3(1, i % 5 == 0 ? 8 : 4))
                    .setOrigin(Relative.CENTER)
                    .setPos(new V3(
                            WHEEL_CENTER + Math.sin(radians) * radius,
                            WHEEL_CENTER - Math.cos(radians) * radius
                    ))
                    .setRotation(new V3(0, 0, angle))
                    .setColor(NewYearMenuTheme.MUTED)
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

    public void openWith(View view) {
        useProtectionCatalyst = view.isUseProtectionCatalyst();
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
                && (view.getResult() == Result.SUCCESS || view.getResult() == Result.FAILURE
                || view.getResult() == Result.PROTECTED)) {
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

    private void requestProtection(boolean enabled) {
        if (payload == null || pending != null || isLocked()) {
            return;
        }
        if (!enabled) {
            setProtection(false);
            return;
        }
        if (!payload.getProtectionCrystals().greaterThan(0)) {
            UUID sessionId = payload.getSessionId();
            percentInput.setFocused(false, null);
            catalystPurchaseModal.load("awakening-protection-catalyst");
            catalystPurchaseModal.setOnSuccessPurchase(() -> {
                if (Enginex.getCurrentScreen() == this && payload != null
                        && Objects.equals(sessionId, payload.getSessionId())
                        && pending == null && !isLocked()) {
                    schedulePreview(0);
                    submit(request(Action.REFRESH));
                }
            });
            catalystPurchaseModal.open();
            return;
        }
        setProtection(true);
    }

    private void setProtection(boolean enabled) {
        useProtectionCatalyst = enabled;
        clearResult();
        schedulePreview(0);
        renderState();
    }

    private void confirmUpgrade() {
        if (pending != null || isLocked() || !hasCurrentOffer()) {
            return;
        }

        UUID sessionId = payload.getSessionId();
        UUID giftId = selectedGiftId;
        UUID offerId = payload.getOfferId();
        double percent = selectedPercent;
        boolean protectedAttempt = useProtectionCatalyst;

        percentInput.setFocused(false, null);

        confirm(
                SimulatorI18n.of(protectedAttempt ? NewYearI18n.GIFT_PROTECTED_UPGRADE_CONFIRM : NewYearI18n.GIFT_GIFT_UPGRADE_MENU_UPGRADE_CONFIRM, formatPercent(percent)),
                confirmed -> {
                    if (!confirmed
                            || Enginex.getCurrentScreen() != this
                            || payload == null
                            || pending != null
                            || isLocked()) {
                        return;
                    }

                    if (!Objects.equals(sessionId, payload.getSessionId())
                            || !Objects.equals(giftId, selectedGiftId)
                            || !Objects.equals(offerId, payload.getOfferId())
                            || Double.compare(percent, selectedPercent) != 0
                            || protectedAttempt != useProtectionCatalyst
                            || !hasCurrentOffer()) {
                        raiseError(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_CONDITIONS_CHANGED);
                        return;
                    }

                    startUpgrade();
                });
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
        updateTargetAnimation(now);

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

        boolean success = displayedResult == Result.SUCCESS;

        SoundPlayer.play(
                success ? SUCCESS_SOUND : FAILURE_SOUND,
                0.5f,
                1.0f
        );

        selectedPercent = spinPercent;
        previewDueAt = 0;

        syncInput(selectedPercent);

        Gift resultGift = success ? selectedGift() : spinSource;

        if (success && resultGift == null) {
            resultGift = spinTarget;
        }

        if (selectedGift() == null) {
            selectedGiftId = null;
        }

        rebuildInventory();
        renderState();

        resultModal.show(resultGift, success, displayedResult == Result.PROTECTED);
    }

    private void resumeAfterResult() {
        clearResult();

        if (payload == null || Enginex.getCurrentScreen() != this) {
            return;
        }

        if (selectedGift() == null) {
            selectedGiftId = null;
        }

        schedulePreview(0);

        rebuildInventory();
        renderState();
    }

    private Request request(Action action) {
        Request request = new Request();
        request.setUseProtectionCatalyst(useProtectionCatalyst);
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
        return spinning
                || displayedResult != null
                || (pending != null && pending.getAction() == Action.UPGRADE);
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
                && payload.isUseProtectionCatalyst() == useProtectionCatalyst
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
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }

    private static String formatMultiplier(double percent) {
        return formatPercent(GiftUpgradeMath.priceMultiplier(percent));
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
                                ? NewYearMenuTheme.PRIMARY
                                : NewYearMenuTheme.NEUTRAL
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
                    .setPlaySound(false)
                    .setSize(new V3(88, 96))
                    .setButtonColor(selected ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL)
                    .addChild(display, price);

            slot.setOutlineGradientHeight(0.6)
                    .setOutlineGradientColor(HasRarityElement.fromRarity(gift.getRarity()));

            slot.registerEvent(
                    ButtonLeftActionEvent.class,
                    event -> selectGift(gift)
            );

            NewYearTooltips.item(slot, gift);

            giftButtons.add(slot);
            inventory.getLayout().addChild(slot);
        }
    }

    private void renderState() {
        if (payload != null && !payload.getProtectionCrystals().greaterThan(0)) {
            useProtectionCatalyst = false;
        }
        TextureDisplay iconDisplay = payload == null || payload.getProtectionCatalyst() == null
                ? null : payload.getProtectionCatalyst().getTextureDisplay();
        if (!Objects.equals(protectionIconDisplay, iconDisplay)) {
            protectionIconDisplay = iconDisplay;
            protectionIcon.reset();
            if (iconDisplay != null) {
                protectionIcon.apply(iconDisplay);
            }
        }
        protectionIcon.setEnabled(iconDisplay != null);
        String crystals = payload == null ? "0" : payload.getProtectionCrystals().getFormatted();
        protectionCount.setValue(SimulatorI18n.of(NewYearI18n.GIFT_PROTECTION_COUNT, crystals));
        protectionToggle.setStatusInstant(useProtectionCatalyst, false);
        protectionToggle.setInteractive(payload != null && pending == null && !isLocked());
        protectionPanel.setOutlineColor(useProtectionCatalyst ? Palette.CYAN_LIGHT : NewYearMenuTheme.BORDER);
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

        fitText(sourceName, shownSource == null ? NewYearI18n.GIFT_GIFT_UPGRADE_MENU_SELECT_GIFT : shownSource.getDisplayName(), 286, 1);
        fitText(sourcePrice, shownSource == null ? "" : shownSource.getFinalPrice().getFormatted(), 286, 1.1);

        sourcePanel.setOutlineColor(
                shownSource == null
                        ? NewYearMenuTheme.BORDER
                        : HasRarityElement.fromRarity(shownSource.getRarity())
        );

        int count = payload == null || payload.getGifts() == null ? 0 : payload.getGifts().size();

        inventoryTitle.setValue(SimulatorI18n.of(NewYearI18n.COMMON_YOUR_GIFTS_COUNT, count));
        emptyInventory.setEnabled(count == 0);

        renderTarget();
        renderWheel(enteredPercent);

        upgradeButton.setText(spinning ? NewYearI18n.GIFT_GIFT_UPGRADE_MENU_UPGRADING : NewYearI18n.GIFT_GIFT_UPGRADE_MENU_UPGRADE_GIFT_BUTTON);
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
                            ? NewYearMenuTheme.PRIMARY
                            : NewYearMenuTheme.NEUTRAL
            );
        }

        String status = "";
        boolean error = false;

        if (pending != null && timedOut) {
            status = NewYearI18n.GIFT_GIFT_UPGRADE_MENU_RESPONSE_DELAYED;
        } else if (enteredPercent == null) {
            status = NewYearI18n.GIFT_GIFT_UPGRADE_MENU_CHANCE_RANGE;
            error = true;
        } else if (payload != null && payload.getResult() == Result.ERROR && pending == null && previewDueAt == 0) {
            status = payload.getMessage();
            error = true;
        }

        fitText(statusText, status, 296, 0.9);
        statusText.setColor(error ? Palette.RED : NewYearMenuTheme.MUTED);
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
        preview.setPrice(source.getPrice().multiply(GiftUpgradeMath.priceMultiplier(percent)));
        preview.setPriceBonus(source.getPriceBonus());
        preview.setLevel(source.getLevel());
        preview.setToyCondition(source.getToyCondition());
        preview.setToyWeight(source.getToyWeight());
        return preview;
    }

    private void renderTarget() {
        boolean visible = shownTarget != null;

        targetEmpty.setPos(new V3(160, 277));
        targetEmpty.setEnabled(!visible);

        targetTitle.setEnabled(visible);
        targetDisplay.setEnabled(visible);
        targetName.setEnabled(visible);
        targetPriceLabel.setEnabled(visible);
        targetPrice.setEnabled(visible);
        targetMultiplier.setEnabled(visible);

        if (!visible) {
            fitText(
                    targetEmpty,
                    shownSource == null
                            ? NewYearI18n.GIFT_GIFT_UPGRADE_MENU_SELECT_GIFT
                            : readPercent() == null
                            ? NewYearI18n.GIFT_GIFT_UPGRADE_MENU_ENTER_CHANCE
                            : NewYearI18n.GIFT_GIFT_UPGRADE_MENU_PREPARING_UPGRADE,
                    286,
                    1
            );
            return;
        }

        double percent = spinning || displayedResult != null ? spinPercent : selectedPercent;

        targetDisplay.setAlpha(1);
        targetDisplay.setScale(1);
        targetDisplay.setPos(new V3(68, 84));

        fitText(
                targetTitle,
                spinning ? NewYearI18n.GIFT_GIFT_UPGRADE_MENU_UPGRADING_UPPER : NewYearI18n.GIFT_GIFT_UPGRADE_MENU_AFTER_UPGRADE,
                286,
                1.15
        );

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
                SimulatorI18n.of(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_PRICE_MULTIPLIER, formatMultiplier(percent)),
                286,
                1.2
        );

        updateTargetAnimation(System.nanoTime());
    }

    private void updateTargetAnimation(long now) {
        if (!spinning || shownTarget == null) {
            targetDisplay.setAlpha(1);
            targetDisplay.setScale(1);
            targetDisplay.setPos(new V3(68, 84));

            for (Rectangle sparkle : sparkles) {
                sparkle.setEnabled(false);
            }

            return;
        }

        double elapsed = Math.max(0, (now - spinStartedAt) / 1_000_000_000.0);

        double stopProgress = stopping
                ? Math.min(1, Math.max(0, (now - stoppingStartedAt) / (STOP_SECONDS * 1_000_000_000.0)))
                : 0;

        double fadeIn = Math.min(1, elapsed / 0.4);
        double intensity = fadeIn * (0.4 + stopProgress * 0.6);

        double pulse = 0.5 + 0.5 * Math.sin(elapsed * (6 + stopProgress * 4));

        double shakeX = (Math.sin(elapsed * 37) + Math.sin(elapsed * 61) * 0.35) * 2.4 * intensity;

        double shakeY = Math.sin(elapsed * 43) * 1.4 * intensity;
        double scale = 1 + pulse * 0.035 * intensity;

        targetDisplay.setEnabled(true);
        targetDisplay.setAlpha(1);
        targetDisplay.setScale(scale);
        targetDisplay.setPos(new V3(
                68 + 184 * (1 - scale) / 2 + shakeX,
                84 + 184 * (1 - scale) / 2 + shakeY
        ));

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
                displayedResult == Result.FAILURE ? CHANCE_RED : valid ? chanceColor(percent / 100.0) : NewYearMenuTheme.MUTED
        );
        String caption;
        if (spinning) {
            caption = NewYearI18n.GIFT_GIFT_UPGRADE_MENU_UPGRADING_UPPER;
        } else if (displayedResult == Result.SUCCESS) {
            caption = NewYearI18n.GIFT_GIFT_UPGRADE_MENU_SUCCESS;
        } else if (displayedResult == Result.FAILURE) {
            caption = NewYearI18n.GIFT_GIFT_UPGRADE_MENU_FAILURE;
        } else if (displayedResult == Result.PROTECTED) {
            caption = NewYearI18n.GIFT_PROTECTION_WORKED;
        } else if (!valid) {
            caption = NewYearI18n.GIFT_GIFT_UPGRADE_MENU_ENTER_CHANCE_UPPER;
        } else {
            caption = percent <= 25 ? NewYearI18n.GIFT_GIFT_UPGRADE_MENU_LOW_CHANCE : percent <= 60 ? NewYearI18n.GIFT_GIFT_UPGRADE_MENU_MEDIUM_CHANCE : NewYearI18n.GIFT_GIFT_UPGRADE_MENU_HIGH_CHANCE;
        }
        fitText(chanceCaption, caption, 196, 0.95);
        chanceCaption.setColor(displayedResult == Result.FAILURE ? Palette.RED : displayedResult == Result.SUCCESS ? Palette.GREEN : NewYearMenuTheme.MUTED);
        fitText(multiplierText, valid ? SimulatorI18n.of(NewYearI18n.GIFT_GIFT_UPGRADE_MENU_PRICE_MULTIPLIER, formatMultiplier(percent)) : "", 196, 0.95);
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
            SoundPlayer.play(SPIN_TICK_SOUND, 0.3f, 1.0f);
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
        resultModal.hide();

        displayedResult = null;
        spinSource = null;
        spinTarget = null;

        setNeedleAngle(180);

        targetDisplay.setAlpha(1);
        targetDisplay.setScale(1);
        targetDisplay.setPos(new V3(68, 84));

        targetEmpty.setPos(new V3(160, 277));
        updateTargetAnimation(System.nanoTime());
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

    static void fitText(Text text, String value, double maxWidth, double preferredScale) {
        String singleLine = value == null ? "" : TextUtil.getLocalizedText(value).replace('\n', ' ').replace('\r', ' ');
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
        return new Button().setText(value).setSize(new V3(width, height)).setButtonColor(NewYearMenuTheme.NEUTRAL);
    }

    private static CarvedRectangle panel(double width, double height) {
        return new CarvedRectangle().setSize(new V3(width, height))
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .setCarveSize(2);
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
                appendArc(buffer, winningStart + winningSize, 360 - winningSize, NewYearMenuTheme.CARD, alpha);
                appendChanceArc(buffer, winningStart, winningSize, alpha);
                tessellator.draw();
            } finally {
                GlStateManager.enableTexture2D();
                GlStateManager.disableBlend();
                GlStateManager.color(1, 1, 1, 1);
                GlStateManager.shadeModel(previousShadeModel);
            }
        }

        private static double polygonRadius(double angle, double radius) {
            double sector = Math.PI * 2 / 12;
            double normalized = (angle % sector + sector) % sector;
            double local = normalized - sector / 2;

            return radius * Math.cos(sector / 2) / Math.cos(local);
        }

        private static void appendArc(
                BufferBuilder buffer,
                double startDegrees,
                double sweepDegrees,
                Color color,
                double alpha
        ) {
            if (sweepDegrees <= 0) {
                return;
            }

            List<Double> points = arcPoints(startDegrees, sweepDegrees);

            double innerRadius = RING_RADIUS - HALF_THICKNESS;
            double outerRadius = RING_RADIUS + HALF_THICKNESS;

            int opacity = (int) Math.round(color.getIntAlpha() * Math.max(0, Math.min(1, alpha)));

            for (int i = 0; i < points.size() - 1; i++) {
                double from = Math.toRadians(points.get(i));
                double to = Math.toRadians(points.get(i + 1));

                vertex(buffer, from, innerRadius, color.getIntR(), color.getIntG(), color.getIntB(), opacity);
                vertex(buffer, to, innerRadius, color.getIntR(), color.getIntG(), color.getIntB(), opacity);
                vertex(buffer, to, outerRadius, color.getIntR(), color.getIntG(), color.getIntB(), opacity);
                vertex(buffer, from, outerRadius, color.getIntR(), color.getIntG(), color.getIntB(), opacity);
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

            List<Double> points = arcPoints(startDegrees, sweepDegrees);

            double innerRadius = RING_RADIUS - HALF_THICKNESS;
            double outerRadius = RING_RADIUS + HALF_THICKNESS;

            for (int i = 0; i < points.size() - 1; i++) {
                double fromDegrees = points.get(i);
                double toDegrees = points.get(i + 1);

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

        private static List<Double> arcPoints(double start, double sweep) {
            double end = start + sweep;

            SortedSet<Double> points = new TreeSet<>();
            points.add(start);
            points.add(end);

            int steps = Math.max(1, (int) Math.ceil(sweep));

            for (int i = 1; i < steps; i++) {
                points.add(start + sweep * i / steps);
            }

            for (double corner = (Math.floor(start / 30) + 1) * 30;
                corner < end;
                corner += 30) {
                points.add(corner);
            }

            return new ArrayList<>(points);
        }

        private static void vertex(
                BufferBuilder buffer,
                double angle,
                double radius,
                int red,
                int green,
                int blue,
                int alpha
        ) {
            double projectedRadius = polygonRadius(angle, radius);

            buffer.pos(
                    WHEEL_CENTER + Math.sin(angle) * projectedRadius,
                    WHEEL_CENTER - Math.cos(angle) * projectedRadius,
                    0
            ).color(red, green, blue, alpha).endVertex();
        }
    }
}
