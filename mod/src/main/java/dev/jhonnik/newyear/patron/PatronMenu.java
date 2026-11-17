package dev.jhonnik.newyear.patron;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearSound;
import gg.cristalix.enginex.sound.SoundPlayer;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.bedrock.BedrockRenderContext;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.model.type.UIBedrockModel;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class PatronMenu extends AbstractMenu {
    private static final String SLOT_PRODUCT = "patron-slot";
    private static final String SUMMON_PRODUCT = "patron-key";
    private static final String KEY = "";
    private static final String CRYSTAL = "";
    private static final double WIDTH = 1160;
    private static final double HEIGHT = 610;
    private static final double LEFT_WIDTH = 286;
    private static final double CENTER_WIDTH = 468;
    private static final double RIGHT_WIDTH = 378;
    private static final double CENTER_LEFT = 300;
    private static final double RIGHT_LEFT = 782;
    private static final double SCENE_HEIGHT = 522;
    private static final long RESULT_TIME = 1_800_000_000L;
    private static final long KEY_RESULT_TIME = 2_500_000_000L;
    private static final long BALANCE_INTERVAL = 15_000_000_000L;

    private static final Color FROST = Palette.CYAN_LIGHT;
    private static final Color ACTIVE = Palette.GREEN_LIGHT;
    private static final Color GOLD = Palette.YELLOW_LIGHT;

    private static final String TICK_SOUND = NewYearSound.UPGRADER_TICK;
    private static final String RESULT_SOUND = NewYearSound.UPGRADER_SUCCESS;
    private static final String SELECT_SOUND = NewYearSound.UI_CLICK;

    private final PatronManager manager;
    private final Random random = new Random();
    private final Container left = new Container();
    private final Container right = new Container();
    private final CarvedRectangle scene = panel(CENTER_WIDTH, SCENE_HEIGHT);
    private final CarvedRectangle summonFooter = panel(CENTER_WIDTH, 74).setPos(new V3(CENTER_LEFT, 536));
    private final Container portraits = new Container().setSize(new V3(WIDTH, HEIGHT));
    private final Image rays = effectImage(350);
    private final Image outerRays = effectImage(430);

    private final List<Rectangle> particles = new ArrayList<>();
    private final List<Rectangle> halo = new ArrayList<>();
    private final List<Rectangle> platform = new ArrayList<>();
    private final List<Rectangle> progressDots = new ArrayList<>();
    private final List<Color> rollHistoryColors = new ArrayList<>();

    private final Container summonProgress = new Container().setSize(new V3(240, 12)).setOrigin(Relative.CENTER).setInteractive(false);
    private final Text patronName = centered("", 1.3).setFont(Font.MINECRAFT_FIVE).setColor(NewYearMenuTheme.TITLE);
    private final Text patronRarity = centered("", 1).setColor(NewYearMenuTheme.MUTED);
    private final Text status = centered("", 1).setColor(NewYearMenuTheme.TITLE);
    private final Text collectionCount = new Text().setOrigin(Relative.TOP_RIGHT).setPos(new V3(RIGHT_WIDTH - 16, 43)).setScale(0.9).setColor(NewYearMenuTheme.MUTED);
    private final Text fragments = new Text().setPos(new V3(16, 275)).setScale(0.95).setColor(NewYearMenuTheme.MUTED);
    private final Text headerBalance = new Text().setOriginAndAlign(Relative.RIGHT).setPos(new V3(-16, 0)).setScale(1.1).setColor(NewYearMenuTheme.TITLE);
    private final ProgressBar fragmentProgress = new ProgressBar().setSize(new V3(LEFT_WIDTH - 32, 10)).setPos(new V3(16, 309)).setCarveSize(1).setInset(1);

    private final VerticalScrollView<VerticalLayout> activeStats = new VerticalScrollView<>(VerticalLayout.class);
    private final VerticalScrollView<VerticalLayout> previewStats = new VerticalScrollView<>(VerticalLayout.class);
    private final VerticalScrollView<VerticalLayout> collection = new VerticalScrollView<>(VerticalLayout.class);

    private final Button[] slots = new Button[3];
    private final Text[] slotNames = new Text[3];
    private final Text[] slotCaptions = new Text[3];
    private final Text[] slotBadges = new Text[3];
    private final Rectangle[] slotMarkers = new Rectangle[3];

    private final Button equip = button(NewYearI18n.PATRON_PATRON_MENU_INSTALL, 214);
    private final Button remove = button(NewYearI18n.PATRON_PATRON_MENU_REMOVE, 214);
    private final Button roll = button(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_SUMMON_ONE, KEY), 210);
    private final Button paidRoll = button(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_SUMMON_PRICE, CRYSTAL), 210);

    private final DonateModal slotModal = new DonateModal();
    private final DonateModal paidModal = new DonateModal();

    private final Map<String, Model> previews = new LinkedHashMap<>();
    private final Map<String, Model> icons = new LinkedHashMap<>();
    private final Map<String, Text> collectionNames = new LinkedHashMap<>();
    private final Map<String, Text> collectionRarities = new LinkedHashMap<>();
    private final Map<String, Text> collectionBadges = new LinkedHashMap<>();
    private final Map<String, Text> collectionChances = new LinkedHashMap<>();
    private final Map<String, Button> collectionButtons = new LinkedHashMap<>();
    private final List<Model> models = new ArrayList<>();

    private final Container keyReward = new Container().setSize(new V3(220, 150)).setOrigin(Relative.CENTER).setInteractive(false);
    private final Image keyGlow = effectImage(160);
    private final Text rewardKey = centered(KEY, 3.8).setPos(new V3(110, 62)).setColor(GOLD);
    private final Text rewardTitle = centered(NewYearI18n.PATRON_PATRON_MENU_KEY_ASSEMBLED, 0.95).setFont(Font.MINECRAFT_FIVE).setPos(new V3(110, 115)).setColor(GOLD);
    private final Text rewardCount = centered("", 0.9).setPos(new V3(110, 138)).setColor(Palette.WHITE);
    private final List<Rectangle> keyShards = new ArrayList<>();

    private List<PatronPayload.Patron> renderedCatalog = Collections.emptyList();
    private PatronPayload.State state;

    private String previewId;
    private String displayedId;
    private String winnerId;
    private int selectedSlot;

    private boolean pending;
    private boolean rolling;
    private boolean revealHold;
    private boolean expandedScene;
    private boolean keySoundPlayed;

    private boolean paidPriceReady;
    private boolean priceRequestPending;

    private int paidPrice = 149;
    private Integer crystalBalance;
    private int priceVersion;

    private UUID animatedRequest;
    private Set<String> ownedBeforeRoll = new HashSet<>();

    private final List<String> sequence = new ArrayList<>();
    private double[] switchTimes = new double[0];
    private int sequenceIndex;

    private long rollStartedAt;
    private double rollDuration;

    private long characterShownAt;
    private long revealStartedAt;
    private long statusExpiresAt;
    private long nextBalanceRefresh;

    private Color effectColor = FROST;

    public PatronMenu(PatronManager manager) {
        this.manager = manager;

        Container body = new Container().setSize(new V3(WIDTH, HEIGHT));

        createLeftPanel();
        createRightPanel();
        createScene();
        createKeyReward();

        left.setSize(new V3(LEFT_WIDTH, HEIGHT));
        right.setPos(new V3(RIGHT_LEFT, 0));
        right.setSize(new V3(RIGHT_WIDTH, HEIGHT));

        roll.setPos(new V3(16, 15));
        roll.setSize(new V3(210, 44));
        roll.setButtonColor(NewYearMenuTheme.PRIMARY);
        roll.getTextElement().setScale(1.05);

        paidRoll.setPos(new V3(242, 15));
        paidRoll.setSize(new V3(210, 44));
        paidRoll.setButtonColor(ButtonColor.BLUE_86);
        paidRoll.getTextElement().setScale(1.05);

        roll.setTooltip(NewYearI18n.PATRON_PATRON_MENU_SUMMON_TOOLTIP);
        paidRoll.setTooltip(NewYearI18n.PATRON_PATRON_MENU_BUY_AND_SUMMON_TOOLTIP);

        summonFooter.addChild(roll, paidRoll);
        body.addChild(left, right, scene, summonFooter);
        getRootElement().addChild(body);

        setHeader(NewYearI18n.PATRON_PATRON_MENU_PATRONS);
        header.getBackgroundCarved().addChild(headerBalance);

        addModal(slotModal);
        addModal(paidModal);

        slotModal.setOnSuccessPurchase(() -> {
            manager.request(PatronPayload.Action.REFRESH, 0, null);
            nextBalanceRefresh = 0;
        });

        paidModal.setOnSuccessPurchase(() -> {
            nextBalanceRefresh = 0;
            manager.rollAfterPurchase();
        });

        paidRoll.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (isBusy() || !paidPriceReady || state.getPatrons().isEmpty()) {
                return;
            }
            paidModal.load(SUMMON_PRODUCT);
            paidModal.open();
        });

        roll.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (isBusy() || state.getKeys() <= 0 || state.getPatrons().isEmpty()) {
                return;
            }
            manager.request(PatronPayload.Action.ROLL, 0, null);
        });

        equip.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (!canEquip()) {
                return;
            }
            manager.request(PatronPayload.Action.EQUIP, selectedSlot, previewId);
        });

        remove.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (isBusy() || !state.getUnlockedSlots().contains(selectedSlot) || !state.getEquipped().containsKey(selectedSlot)) {
                return;
            }
            manager.request(PatronPayload.Action.UNEQUIP, selectedSlot, null);
        });

        registerEvent(PreTransformEvent.class, event -> tick());

        resetState();
        TutorialSequence info = new TutorialSequence("new-year-patrons");
        addTutorialSequence(info);
        setInfoSequence(info);
    }

    private void createLeftPanel() {
        CarvedRectangle slotsPanel = panel(LEFT_WIDTH, 254);
        slotsPanel.addChild(heading(NewYearI18n.PATRON_PATRON_MENU_SLOTS, LEFT_WIDTH - 32, 16, 16));

        for (int index = 0; index < slots.length; index++) {
            final int slot = index;
            Button button = button("", LEFT_WIDTH - 32).setSize(new V3(LEFT_WIDTH - 32, 58)).setPos(new V3(16, 46 + index * 64));
            Text name = new Text().setFont(Font.MINECRAFT_FIVE).setPos(new V3(14, 10)).setScale(0.9).setClientAutoSkip(196 / 0.9).setColor(NewYearMenuTheme.TITLE);
            Text caption = new Text().setPos(new V3(14, 35)).setScale(0.78).setClientAutoSkip(132 / 0.78).setColor(NewYearMenuTheme.MUTED);
            Text number = centered(String.valueOf(index + 1), 0.85).setFont(Font.MINECRAFT_FIVE).setPos(new V3(234, 17)).setColor(NewYearMenuTheme.MUTED);
            Text badge = new Text().setOrigin(Relative.TOP_RIGHT).setPos(new V3(240, 37)).setScale(0.68).setColor(ACTIVE);
            Rectangle marker = new Rectangle().setPos(new V3(0, 9)).setSize(new V3(3, 40)).setInteractive(false);

            button.addChild(marker, name, caption, number, badge);
            button.registerEvent(ButtonLeftActionEvent.class, event -> selectSlot(slot));

            slots[index] = button;
            slotNames[index] = name;
            slotCaptions[index] = caption;
            slotBadges[index] = badge;
            slotMarkers[index] = marker;

            slotsPanel.addChild(button);
        }

        CarvedRectangle bonuses = panel(LEFT_WIDTH, 342).setPos(new V3(0, 268));
        bonuses.addChild(heading(NewYearI18n.PATRON_PATRON_MENU_BONUSES, LEFT_WIDTH - 32, 16, 16));

        configureScroll(activeStats, LEFT_WIDTH - 32, 190);
        activeStats.setPos(new V3(16, 48));

        fragmentProgress.setColor(NewYearMenuTheme.CARD);
        fragmentProgress.getBar().setColor(GOLD);
        fragmentProgress.setText("");

        bonuses.addChild(activeStats, separator(LEFT_WIDTH - 32).setPos(new V3(16, 254)), fragments, fragmentProgress);
        left.addChild(slotsPanel, bonuses);
    }

    private void createRightPanel() {
        CarvedRectangle background = panel(RIGHT_WIDTH, HEIGHT);
        background.addChild(heading(NewYearI18n.PATRON_PATRON_MENU_COLLECTION, RIGHT_WIDTH - 32, 16, 16), collectionCount);

        configureScroll(collection, RIGHT_WIDTH - 28, 342);
        collection.setPos(new V3(14, 67));
        collection.getLayout().setSpacing(8);

        configureScroll(previewStats, RIGHT_WIDTH - 32, 136);
        previewStats.setPos(new V3(16, 458));

        background.addChild(collection, separator(RIGHT_WIDTH - 32).setPos(new V3(16, 423)), heading(NewYearI18n.PATRON_PATRON_MENU_BONUSES, RIGHT_WIDTH - 32, 16, 436), previewStats);
        right.addChild(background);
    }

    private void createScene() {
        scene.addChild(outerRays, rays);

        for (int index = 0; index < 72; index++) {
            Rectangle segment = effectRectangle();
            halo.add(segment);
            scene.addChild(segment);
        }

        for (int index = 0; index < 48; index++) {
            Rectangle segment = effectRectangle();
            platform.add(segment);
            scene.addChild(segment);
        }

        for (int index = 0; index < 72; index++) {
            Rectangle particle = effectRectangle();
            particles.add(particle);
            scene.addChild(particle);
        }

        for (int index = 0; index < 12; index++) {
            Rectangle dot = effectRectangle().setSize(new V3(12, 3)).setPos(new V3(10 + index * 20, 6));
            progressDots.add(dot);
            summonProgress.addChild(dot);
        }

        equip.setPos(new V3(16, 444));
        remove.setPos(new V3(238, 444));
        equip.setButtonColor(NewYearMenuTheme.PRIMARY);
        remove.setButtonColor(NewYearMenuTheme.PRIMARY);
        equip.getTextElement().setScale(1);
        remove.getTextElement().setScale(1);

        scene.addChild(portraits, patronName, patronRarity, equip, remove, summonProgress, status);
        layoutScene(false);
    }

    private void createKeyReward() {
        keyGlow.setPos(new V3(110, 62));
        keyGlow.setColor(GOLD);
        keyReward.addChild(keyGlow);

        for (int index = 0; index < 18; index++) {
            Rectangle shard = effectRectangle().setSize(new V3(5, 9)).setColor(GOLD);
            keyShards.add(shard);
            keyReward.addChild(shard);
        }

        keyReward.addChild(rewardKey, rewardTitle, rewardCount);
        keyReward.setEnabled(false);
        scene.addChild(keyReward);
    }

    private void layoutScene(boolean expanded) {
        expandedScene = expanded;
        double width = expanded ? WIDTH : CENTER_WIDTH;
        double center = width / 2;
        double modelY = expanded ? 310 : 262;

        scene.setPos(new V3(expanded ? 0 : CENTER_LEFT, 0));
        scene.setSize(new V3(width, expanded ? HEIGHT : SCENE_HEIGHT));

        patronName.setPos(new V3(center, expanded ? 52 : 40));
        patronName.setScale(expanded ? 1.65 : 1.3);
        patronName.setClientAutoSkip((expanded ? 850 : 430) / (expanded ? 1.65 : 1.3));

        patronRarity.setPos(new V3(center, expanded ? 90 : 70));
        patronRarity.setScale(expanded ? 1.1 : 0.95);

        status.setPos(new V3(center, expanded ? 575 : 506));
        status.setScale(expanded ? 1.05 : 0.95);
        status.setClientAutoSkip((expanded ? 880 : 430) / (expanded ? 1.05 : 0.95));

        summonProgress.setPos(new V3(center, 538));

        rays.setPos(new V3(center, modelY));
        outerRays.setPos(new V3(center, modelY));

        double raysSize = expanded ? 510 : 350;
        double outerSize = expanded ? 660 : 430;

        rays.setSize(new V3(raysSize, raysSize));
        outerRays.setSize(new V3(outerSize, outerSize));

        keyReward.setPos(new V3(center + 330, modelY));

        for (Model model : previews.values()) {
            model.setPos(new V3(center, modelY));
        }
    }

    private static CarvedRectangle panel(double width, double height) {
        return new CarvedRectangle().setSize(new V3(width, height)).setCarveSize(2).setColor(NewYearMenuTheme.PANEL).setOutlineColor(NewYearMenuTheme.BORDER);
    }

    private static Rectangle separator(double width) {
        return new Rectangle().setSize(new V3(width, 1)).setColor(NewYearMenuTheme.BORDER).setInteractive(false);
    }

    private static Rectangle effectRectangle() {
        return new Rectangle().setOrigin(Relative.CENTER).setColor(FROST).setInteractive(false);
    }

    private static Image effectImage(double size) {
        return new Image(SimulatorTexture.SPIN).setOrigin(Relative.CENTER).setSize(new V3(size, size)).setColor(FROST).setInteractive(false);
    }

    private static Button button(String value, double width) {
        return new Button(value).setSize(new V3(width, 38)).setButtonColor(NewYearMenuTheme.NEUTRAL);
    }

    private static Text centered(String value, double scale) {
        return new Text(value).setOrigin(Relative.CENTER).setScale(scale);
    }

    private static TitleElement heading(String value, double width, double x, double y) {
        TitleElement title = new TitleElement().setTitle(value).setMaxWidth(width);
        title.setPos(new V3(x, y));
        title.getText().setScale(1);
        return title;
    }

    private static void configureScroll(VerticalScrollView<VerticalLayout> scroll, double width, double height) {
        scroll.setSize(new V3(width, height));
        scroll.getLayout().setSpacing(10);
        scroll.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        scroll.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
    }

    public void setPending(boolean pending) {
        this.pending = pending;
        updateControls();
    }

    public void showStatus(String message) {
        status.setValue(message == null ? "" : message);
        statusExpiresAt = message == null || message.isEmpty() ? 0 : System.nanoTime() + 3_000_000_000L;
    }

    public void apply(PatronPayload.State next) {
        Set<String> previousOwned = state == null ? new HashSet<String>() : new HashSet<>(state.getOwned());

        state = next;
        pending = false;
        rolling = false;
        revealHold = false;
        revealStartedAt = 0;
        keySoundPlayed = false;

        if (!renderedCatalog.equals(next.getPatrons())) {
            rebuildCatalog();
        }

        if (find(previewId) == null) {
            previewId = next.getPatrons().isEmpty() ? null : next.getPatrons().get(0).getId();
        }

        if (!next.getUnlockedSlots().contains(selectedSlot)) {
            selectedSlot = 0;
        }

        renderStats(activeStats, next.getActiveStats(), NewYearI18n.PATRON_PATRON_MENU_NO_ACTIVE_BONUSES, LEFT_WIDTH - 52);

        fragments.setValue(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_SHARDS, next.getFragments(), next.getFragmentsPerKey()));
        fragments.setTooltip(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_SHARDS_TOOLTIP, next.getFragmentsPerKey()));

        fragmentProgress.setProgressInstant(clamp(next.getFragments() / (double) Math.max(1, next.getFragmentsPerKey())));
        collectionCount.setValue(next.getPatrons().stream().filter(p -> next.getOwned().contains(p.getId())).count() + " / " + next.getPatrons().size());

        updateHeader();
        updateCollection();
        showStatus("");

        if (next.getWinnerId() != null && !Objects.equals(animatedRequest, next.getRequestId())) {
            animatedRequest = next.getRequestId();
            winnerId = next.getWinnerId();

            if (!next.isDuplicate()) {
                previousOwned.remove(winnerId);
            }

            ownedBeforeRoll = previousOwned;

            if (find(winnerId) != null) {
                if (next.getRollMillis() > 0) {
                    startRoll();
                } else {
                    finishRoll();
                }
            } else {
                showPreview();
            }
        } else {
            showPreview();
        }

        if (next.getError() != null && !next.getError().isEmpty()) {
            showStatus(next.getError());
        }

        updateControls();

        if (next.isOpenMenu()) {
            refreshPaidInfo();
        }
    }

    public void focusPodium(int slot) {
        if (state == null || isBusy() || slot < 0 || slot >= 3) {
            return;
        }

        if (!state.getUnlockedSlots().contains(slot)) {
            selectSlot(slot);
            return;
        }

        String installed = state.getEquipped().get(slot);

        if (find(installed) != null) {
            focusPatron(installed, slot);
            return;
        }

        for (PatronPayload.Patron patron : state.getPatrons()) {
            if (state.getOwned().contains(patron.getId()) && equippedSlot(patron.getId()) == null) {
                previewId = patron.getId();
                break;
            }
        }

        selectSlot(slot);
    }

    private void rebuildCatalog() {
        releaseModels();

        portraits.clearChildren();
        collection.clearChildren();

        previews.clear();
        icons.clear();
        collectionNames.clear();
        collectionRarities.clear();
        collectionBadges.clear();
        collectionChances.clear();
        collectionButtons.clear();

        renderedCatalog = new ArrayList<>(state.getPatrons());

        for (PatronPayload.Patron patron : state.getPatrons()) {
            Model preview = createModel(patron, 288, 350);
            preview.setEnabled(false);

            previews.put(patron.getId(), preview);
            portraits.addChild(preview);

            Button row = button("", 328).setSize(new V3(328, 100));

            Model icon = createModel(patron, 70, 78);
            icon.setPos(new V3(44, 50));

            Text name = new Text().setFont(Font.MINECRAFT_FIVE).setPos(new V3(90, 12)).setScale(0.92).setColor(NewYearMenuTheme.TITLE);
            Text rarity = new Text(patron.getRarity()).setPos(new V3(90, 34)).setScale(0.85).setClientAutoSkip(224 / 0.85);
            Text badge = new Text().setPos(new V3(90, 79)).setScale(0.78).setColor(ACTIVE);
            Text chance = new Text(String.format(Locale.ROOT, "%.3f%%", patron.getChance())).setOrigin(Relative.TOP_RIGHT).setPos(new V3(314, 79)).setScale(0.82).setColor(NewYearMenuTheme.MUTED);

            chance.setTooltip(NewYearI18n.PATRON_PATRON_MENU_CHANCE_TOOLTIP);

            row.addChild(icon, name, rarity, badge, chance);

            row.registerEvent(ButtonLeftActionEvent.class, event -> {
                if (isBusy()) {
                    return;
                }

                previewId = patron.getId();
                revealStartedAt = 0;

                showStatus("");
                showPreview();
            });

            String id = patron.getId();

            icons.put(id, icon);
            collectionNames.put(id, name);
            collectionRarities.put(id, rarity);
            collectionBadges.put(id, badge);
            collectionChances.put(id, chance);
            collectionButtons.put(id, row);

            collection.addChild(row);
        }

        collection.setScrollProgress(0);
    }

    private void updateHeader() {
        if (state == null) {
            headerBalance.setValue("");
            return;
        }

        headerBalance.setValue(KEY + " " + state.getKeys() + "     " + CRYSTAL + " " + (crystalBalance == null ? "..." : crystalBalance));
    }

    private void refreshPaidInfo() {
        if (state == null || priceRequestPending) {
            return;
        }

        final int version = ++priceVersion;

        priceRequestPending = true;
        nextBalanceRefresh = System.nanoTime() + BALANCE_INTERVAL;

        DonateModal.requestProduct(SUMMON_PRODUCT, 1).whenComplete((product, error) -> Enginex.getMinecraft().execute(() -> {
            if (version != priceVersion) {
                return;
            }

            priceRequestPending = false;

            if (state == null) {
                return;
            }

            if (error != null || product == null) {
                if (error != null) {
                    LoggerUtils.error("Failed to load patron summon product", error);
                }
                updateControls();
                return;
            }

            paidPrice = NumberUtils.getDiscountedPrice(product.getPrice(), product.getDiscount());
            crystalBalance = product.getPlayerBalance();
            paidPriceReady = true;

            updateHeader();
            updateControls();
        }));
    }

    private Model createModel(PatronPayload.Patron patron, int width, int height) {
        ModelDisplay display = patron.getDisplay();
        Model model = new Model(display);

        model.setSize(new V3(width, height));
        model.setOrigin(Relative.CENTER);

        float scale = (float) (width / Math.max(1, display.getBaseSize()) * display.getScale());
        model.setModelScale(scale);

        double[] position = display.getPos();
        if (position != null && position.length >= 3) {
            model.setModelPosition(new V3(position[0] * scale * 0.8, position[1] * scale * 0.8, position[2] * scale * 0.8));
        }

        double[] rotation = display.getRotation();
        if (rotation != null && rotation.length >= 3) {
            model.setModelRotation(new V3(rotation[0], rotation[1], rotation[2]));
        }

        models.add(model);
        return model;
    }

    private void updateCollection() {
        if (state == null) {
            return;
        }

        for (PatronPayload.Patron patron : state.getPatrons()) {
            String id = patron.getId();
            boolean known = state.getOwned().contains(id);
            Integer equippedSlot = equippedSlot(id);

            int lines = setWrappedName(collectionNames.get(id), known ? patron.getDisplayName() : "???", 224, 0.92);

            double rarityY = 12 + lines * 16 + 5;
            double rowHeight = Math.max(100, rarityY + 56);

            collectionRarities.get(id).setPos(new V3(90, rarityY));
            collectionBadges.get(id).setPos(new V3(90, rowHeight - 21));
            collectionBadges.get(id).setValue(equippedSlot == null ? "" : SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_SLOT, (equippedSlot+1)));
            collectionChances.get(id).setPos(new V3(314, rowHeight - 21));

            icons.get(id).silhouette = !known;
            icons.get(id).setPos(new V3(44, rowHeight / 2));

            Button row = collectionButtons.get(id);
            row.setSize(new V3(328, rowHeight));

            row.setOutlineGradientColor(Objects.equals(previewId, id) ? NewYearMenuTheme.TITLE : equippedSlot != null ? ACTIVE : NewYearMenuTheme.BORDER);

            if (!known) {
                row.setTooltip(NewYearI18n.PATRON_PATRON_MENU_LOCKED_PATRON_TOOLTIP);
            } else if (equippedSlot != null) {
                row.setTooltip(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_ACTIVE_IN_SLOT_TOOLTIP, (equippedSlot+1)));
            } else {
                row.setTooltip(NewYearI18n.PATRON_PATRON_MENU_PREVIEW_TOOLTIP);
            }
        }
    }

    private void selectSlot(int slot) {
        if (isBusy()) {
            return;
        }

        if (!state.getUnlockedSlots().contains(slot)) {
            if (slot == 2) {
                slotModal.load(SLOT_PRODUCT);
                slotModal.open();
            } else {
                showStatus(NewYearI18n.PATRON_PATRON_MENU_SLOT_AFTER_QUEST);
            }
            return;
        }

        selectedSlot = slot;
        revealStartedAt = 0;

        String equipped = state.getEquipped().get(slot);

        if (find(equipped) != null) {
            previewId = equipped;
        }

        showStatus("");
        showPreview();
    }

    private void showPreview() {
        if (state == null) {
            return;
        }

        showCharacter(previewId, state.getOwned(), false);

        PatronPayload.Patron patron = find(previewId);

        if (patron == null) {
            renderStats(
                    previewStats,
                    Collections.<String>emptyList(),
                    NewYearI18n.PATRON_PATRON_MENU_SELECT_PATRON,
                    RIGHT_WIDTH - 52
            );
        } else if (state.getOwned().contains(previewId)) {
            renderStats(
                    previewStats,
                    patron.getStats(),
                    NewYearI18n.PATRON_PATRON_MENU_NO_BONUSES,
                    RIGHT_WIDTH - 52
            );
        } else {
            previewStats.clearChildren();

            previewStats.addChild(
                    new Text(NewYearI18n.PATRON_PATRON_MENU_BONUSES_UNKNOWN)
                            .setScale(0.9)
                            .setColor(NewYearMenuTheme.MUTED),

                    new Text(NewYearI18n.PATRON_PATRON_MENU_BONUSES_UNKNOWN_HINT)
                            .setScale(0.85)
                            .setColor(NewYearMenuTheme.MUTED)
            );
        }

        updateCollection();
        updateControls();
    }

    private void showCharacter(String id, Set<String> knownPatrons, boolean pulse) {
        displayedId = id;

        for (Map.Entry<String, Model> entry : previews.entrySet()) {
            Model model = entry.getValue();
            model.setEnabled(Objects.equals(entry.getKey(), id));
            model.silhouette = !knownPatrons.contains(entry.getKey());
        }

        PatronPayload.Patron patron = find(id);

        if (patron == null) {
            patronName.setValue("");
            patronRarity.setValue("");
            return;
        }

        boolean known = knownPatrons.contains(id);

        patronName.setValue(known ? patron.getDisplayName() : "???");
        patronName.setColor(known ? rarityColor(patron) : NewYearMenuTheme.TITLE);
        patronRarity.setValue(known ? patron.getRarity() : "");
        effectColor = known ? rarityColor(patron) : FROST;

        if (pulse) {
            characterShownAt = System.nanoTime();
        }
    }

    private void prepareProgressDots(int count) {
        summonProgress.clearChildren();
        progressDots.clear();
        rollHistoryColors.clear();

        double spacing = count > 24 ? 10 : 13;

        summonProgress.setSize(new V3(count * spacing, 12));

        for (int index = 0; index < count; index++) {
            Rectangle dot = effectRectangle()
                    .setSize(new V3(spacing - 4, 3))
                    .setPos(new V3(spacing / 2 + index * spacing, 6))
                    .setColor(NewYearMenuTheme.MUTED)
                    .setAlpha(0.18);

            progressDots.add(dot);
            summonProgress.addChild(dot);
        }
    }

    private void startRoll() {
        rolling = true;
        revealHold = false;
        revealStartedAt = 0;

        rollStartedAt = System.nanoTime();
        rollDuration = Math.max(0.001, state.getRollMillis() / 1000.0);

        int count = Math.max(6, Math.min(32, (int) (rollDuration * 7)));

        sequence.clear();
        switchTimes = new double[count];

        String previous = null;

        for (int index = 0; index < count - 1; index++) {
            String next = randomPatron(previous);

            if (index == count - 2 && state.getPatrons().size() > 1 && Objects.equals(next, winnerId)) {
                next = differentPatron(winnerId);
            }

            sequence.add(next);
            previous = next;
        }

        sequence.add(winnerId);
        prepareProgressDots(sequence.size());

        double total = 0;
        double[] intervals = new double[count];

        for (int index = 0; index < count; index++) {
            double progress = index / (double) Math.max(1, count - 1);
            intervals[index] = 0.045 + 0.48 * Math.pow(progress, 3);
            total += intervals[index];
        }

        double elapsed = 0;

        for (int index = 0; index < count; index++) {
            switchTimes[index] = elapsed / total * rollDuration;
            elapsed += intervals[index];
        }

        sequenceIndex = -1;

        showStatus("");
        updateControls();
        advanceRoll(0);
    }

    private String randomPatron(String previous) {
        List<PatronPayload.Patron> patrons = state.getPatrons();
        int index = random.nextInt(patrons.size());
        String id = patrons.get(index).getId();

        if (patrons.size() > 1 && Objects.equals(id, previous)) {
            id = patrons.get((index + 1) % patrons.size()).getId();
        }

        return id;
    }

    private String differentPatron(String id) {
        for (PatronPayload.Patron patron : state.getPatrons()) {
            if (!patron.getId().equals(id)) {
                return patron.getId();
            }
        }

        return id;
    }

    private void advanceRoll(double elapsed) {
        int next = sequenceIndex;

        while (next + 1 < switchTimes.length && elapsed >= switchTimes[next + 1]) {
            next++;
        }

        if (next == sequenceIndex || next < 0) {
            return;
        }

        for (int index = sequenceIndex + 1; index <= next; index++) {
            rollHistoryColors.add(rarityColor(find(sequence.get(index))));
        }

        sequenceIndex = next;

        showCharacter(sequence.get(next), ownedBeforeRoll, true);

        float pitch = (float) (1.22 - clamp(elapsed / rollDuration) * 0.4);

        play(TICK_SOUND, 0.3f, pitch);
    }

    private void finishRoll() {
        rolling = false;
        revealHold = true;
        previewId = winnerId;
        keySoundPlayed = false;

        showPreview();

        long now = System.nanoTime();
        revealStartedAt = now;
        characterShownAt = now;

        if (state.isDuplicate()) {
            showStatus(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_PLUS_SHARD, KEY));
            play(SELECT_SOUND, 0.6f, 0.9f);
        } else {
            showStatus(NewYearI18n.PATRON_PATRON_MENU_NEW_PATRON);
            play(RESULT_SOUND, 0.8f, 1f);
        }

        statusExpiresAt = now + RESULT_TIME;

        rewardCount.setValue(state.getCreatedKeys() > 1 ? SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_PLUS_KEYS, state.getCreatedKeys()) : NewYearI18n.PATRON_PATRON_MENU_PLUS_KEY);

        nextBalanceRefresh = 0;
        updateControls();
    }

    public void focusPatron(String patronId, int slot) {
        if (state == null || rolling || revealHold || find(patronId) == null) {
            return;
        }

        previewId = patronId;

        if (state.getUnlockedSlots().contains(slot)) {
            selectedSlot = slot;
        }

        revealStartedAt = 0;

        showStatus("");
        showPreview();
    }

    private void tick() {
        if (state == null || Enginex.getCurrentScreen() != this) {
            return;
        }

        long now = System.nanoTime();

        if (rolling) {
            double elapsed = (now - rollStartedAt) / 1_000_000_000.0;
            advanceRoll(elapsed);

            if (elapsed >= rollDuration) {
                finishRoll();
            }
        }

        long resultTime = state.getCreatedKeys() > 0 ? KEY_RESULT_TIME : RESULT_TIME;

        if (revealHold && now - revealStartedAt >= resultTime) {
            revealHold = false;
            showStatus("");
            updateControls();
        }

        if (statusExpiresAt > 0 && now >= statusExpiresAt) {
            showStatus("");
        }

        if (!isBusy() && !priceRequestPending && now >= nextBalanceRefresh) {
            refreshPaidInfo();
        }

        updateEffects(now);
        updateKeyReward(now);
    }

    private void updateEffects(long now) {
        double seconds = now / 1_000_000_000.0;
        double switchAge = characterShownAt == 0 ? 10 : (now - characterShownAt) / 1_000_000_000.0;
        double revealAge = revealStartedAt == 0 ? 10 : (now - revealStartedAt) / 1_000_000_000.0;

        double switchPulse = Math.pow(1 - clamp(switchAge / 0.2), 2);
        double revealPulse = Math.pow(1 - clamp(revealAge / 0.85), 2);

        double center = expandedScene ? WIDTH / 2 : CENTER_WIDTH / 2;
        double modelY = expandedScene ? 310 : 262;

        double progress = rolling ? clamp((now - rollStartedAt) / 1_000_000_000.0 / rollDuration) : 1;

        rays.setColor(effectColor.lerpRGB(Palette.WHITE, 0.3));
        rays.setRotation(new V3(0, 0, seconds * 12));
        rays.setScale(1 + Math.sin(seconds * 1.7) * 0.025 + switchPulse * 0.08 + revealPulse * 0.25);
        rays.setAlpha(expandedScene ? 0.27 + switchPulse * 0.18 + revealPulse * 0.35 : 0.13);

        outerRays.setColor(effectColor);
        outerRays.setRotation(new V3(0, 0, -seconds * 7));
        outerRays.setScale(1 + revealPulse * 0.15);
        outerRays.setAlpha(expandedScene ? 0.16 + revealPulse * 0.2 : 0.04);

        for (int index = 0; index < halo.size(); index++) {
            Rectangle segment = halo.get(index);
            double angle = index * Math.PI * 2 / halo.size() + seconds * (rolling ? 0.22 : 0.07);
            double radiusX = expandedScene ? 292 : 183;
            double radiusY = expandedScene ? 190 : 153;

            segment.setPos(new V3(center + Math.cos(angle) * radiusX, modelY + Math.sin(angle) * radiusY));
            segment.setSize(new V3(index % 6 == 0 ? 16 : 8, index % 6 == 0 ? 3 : 2));
            segment.setRotation(new V3(0, 0, Math.toDegrees(angle) + 90));
            segment.setColor(effectColor);

            boolean charged = index / (double) halo.size() <= progress;
            segment.setAlpha(expandedScene ? (charged ? 0.6 : 0.15) + switchPulse * 0.15 : 0.07);
        }

        for (int index = 0; index < platform.size(); index++) {
            Rectangle segment = platform.get(index);
            double angle = index * Math.PI * 2 / platform.size();
            double radius = expandedScene ? 190 : 132;

            segment.setPos(new V3(center + Math.cos(angle) * radius, modelY + (expandedScene ? 168 : 132) + Math.sin(angle) * 25));
            double tangent = Math.toDegrees(Math.atan2(25 * Math.cos(angle), -radius * Math.sin(angle)));

            segment.setRotation(new V3(0, 0, tangent));
            segment.setSize(new V3(expandedScene ? 15 : 10, 2));
            segment.setColor(effectColor);
            segment.setAlpha(expandedScene ? 0.45 + revealPulse * 0.35 : 0.13);
        }

        for (int index = 0; index < progressDots.size(); index++) {
            Rectangle dot = progressDots.get(index);

            if (index < rollHistoryColors.size()) {
                dot.setColor(rollHistoryColors.get(index));
                dot.setAlpha(0.95);
            } else {
                dot.setColor(NewYearMenuTheme.MUTED);
                dot.setAlpha(0.18);
            }
        }

        Model model = previews.get(displayedId);

        if (model != null) {
            double scale = expandedScene ? 1.3 : 1;
            scale *= 1 - switchPulse * 0.075;

            if (revealAge < 1) {
                double appear = 1 - Math.pow(1 - clamp(revealAge / 0.3), 3);
                scale *= 0.85 + appear * 0.15 + Math.sin(revealAge * 13) * Math.exp(-revealAge * 5) * 0.04;
            }

            model.setScale(scale);
            model.setPos(new V3(center, modelY + Math.sin(seconds * 1.7) * 1.6));
        }

        for (int index = 0; index < particles.size(); index++) {
            Rectangle particle = particles.get(index);
            double angle = index * Math.PI * 2 / particles.size();

            if (revealAge >= 0 && revealAge < 1.35) {
                double p = clamp(revealAge / 1.35);
                double travel = 1 - Math.pow(1 - p, 3);
                double radius = 40 + travel * (165 + index % 6 * 22);

                particle.setPos(new V3(center + Math.cos(angle) * radius, modelY + Math.sin(angle) * radius * 0.7 + revealAge * revealAge * 32));
                particle.setSize(new V3(index % 4 == 0 ? 3 : 4, index % 4 == 0 ? 14 : 4));
                particle.setRotation(new V3(0, 0, Math.toDegrees(angle) + revealAge * 70));
                particle.setColor(index % 3 == 0 ? Palette.WHITE : effectColor.lerpRGB(Palette.WHITE, 0.3));
                particle.setAlpha(clamp(revealAge / 0.04) * Math.pow(1 - p, 1.3));
            } else if (rolling) {
                double p = (seconds * 0.45 + index * 0.618) % 1;
                double radius = 55 + (1 - p) * 310;
                double spin = angle + seconds * 0.25;

                particle.setPos(new V3(center + Math.cos(spin) * radius, modelY + Math.sin(spin) * radius * 0.58));
                particle.setSize(new V3(index % 4 == 0 ? 3 : 2, index % 4 == 0 ? 15 : 7));
                particle.setRotation(new V3(0, 0, Math.toDegrees(spin) - 90));
                particle.setColor(effectColor.lerpRGB(Palette.WHITE, 0.4));
                particle.setAlpha(Math.sin(p * Math.PI) * 0.75);
            } else {
                double phase = (seconds * 0.06 + index * 0.618) % 1;
                double span = expandedScene ? 850 : 370;

                particle.setPos(new V3(center - span / 2 + ((index * 97) % 1000) / 1000.0 * span + Math.sin(seconds + index) * 8, 112 + phase * (expandedScene ? 400 : 270)));
                particle.setSize(new V3(3, 3));
                particle.setRotation(new V3(0, 0, 45 + seconds * 12));
                particle.setColor(FROST);
                particle.setAlpha((expandedScene ? 0.15 : 0.04) + Math.pow(Math.sin(seconds * 2 + index), 2) * (expandedScene ? 0.25 : 0.1));
            }
        }
    }

    private void updateKeyReward(long now) {
        boolean visible = revealHold && state != null && state.getCreatedKeys() > 0 && revealStartedAt > 0;
        keyReward.setEnabled(visible);

        if (!visible) {
            return;
        }

        double age = (now - revealStartedAt) / 1_000_000_000.0;
        double gather = clamp(age / 0.7);
        double appear = clamp((age - 0.55) / 0.25);
        double fade = 1 - clamp((age - 2.1) / 0.4);

        keyReward.setAlpha(fade);

        for (int index = 0; index < keyShards.size(); index++) {
            Rectangle shard = keyShards.get(index);
            double angle = index * Math.PI * 2 / keyShards.size() + age * 1.2;
            double radius = 105 * Math.pow(1 - gather, 2);

            shard.setPos(new V3(110 + Math.cos(angle) * radius, 62 + Math.sin(angle) * radius));
            shard.setRotation(new V3(0, 0, Math.toDegrees(angle) + age * 140));
            shard.setAlpha(clamp(age / 0.12) * (1 - gather));
        }

        rewardKey.setAlpha(appear);
        rewardTitle.setAlpha(appear);
        rewardCount.setAlpha(appear);

        double bounceAge = Math.max(0, age - 0.55);

        rewardKey.setScale(3.8 * (0.6 + appear * 0.4 + Math.sin(bounceAge * 12) * Math.exp(-bounceAge * 5) * 0.15));

        keyGlow.setAlpha(appear * 0.55);
        keyGlow.setRotation(new V3(0, 0, age * 35));
        keyGlow.setScale(0.85 + appear * 0.15 + Math.sin(age * 3) * 0.04);

        if (age >= 0.65 && !keySoundPlayed) {
            keySoundPlayed = true;
            play(RESULT_SOUND, 0.5f, 1.3f);
        }
    }

    private void updateControls() {
        boolean hasState = state != null;
        boolean expanded = rolling || revealHold;
        boolean available = hasState && !isBusy();

        if (expandedScene != expanded) {
            layoutScene(expanded);
        }

        left.setEnabled(!expanded);
        right.setEnabled(!expanded);
        summonFooter.setEnabled(!expanded);
        equip.setEnabled(!expanded);
        remove.setEnabled(!expanded);

        summonProgress.setEnabled(expanded);
        status.setEnabled(!rolling);
        patronRarity.setEnabled(!rolling);

        keyReward.setEnabled(revealHold && hasState && state.getCreatedKeys() > 0);

        header.setAlpha(expanded ? 0 : 1);
        header.setInteractive(!expanded);
        header.getCloseButton().setActiveInstant(!expanded);
        header.getBackButton().setActiveInstant(!expanded);

        if (!hasState) {
            equip.setActiveInstant(false);
            remove.setActiveInstant(false);
            roll.setActiveInstant(false);
            paidRoll.setActiveInstant(false);

            for (Button slot : slots) {
                slot.setActiveInstant(false);
            }

            return;
        }

        for (int index = 0; index < slots.length; index++) {
            boolean unlocked = state.getUnlockedSlots().contains(index);
            PatronPayload.Patron installed = find(state.getEquipped().get(index));

            boolean occupied = unlocked && installed != null;
            boolean selected = index == selectedSlot;

            String name;
            String caption;
            String tooltip;

            if (!unlocked) {
                name = index == 2 ? NewYearI18n.PATRON_PATRON_MANAGER_DONATE_SLOT : NewYearI18n.PATRON_PATRON_MANAGER_QUEST_SLOT;
                caption = index == 2 ? NewYearI18n.PATRON_PATRON_MANAGER_OPEN_SLOT : NewYearI18n.PATRON_PATRON_MENU_AFTER_QUEST;
                tooltip = index == 2 ? NewYearI18n.PATRON_PATRON_MENU_DONATE_SLOT_TOOLTIP : NewYearI18n.PATRON_PATRON_MENU_QUEST_SLOT_TOOLTIP;
            } else if (occupied) {
                name = installed.getDisplayName();
                caption = installed.getRarity();
                tooltip = NewYearI18n.PATRON_PATRON_MENU_FILLED_SLOT_TOOLTIP;
            } else {
                name = NewYearI18n.COMMON_FREE;
                caption = "";
                tooltip = NewYearI18n.PATRON_PATRON_MENU_EMPTY_SLOT_TOOLTIP;
            }

            slotNames[index].setValue(name);
            slotCaptions[index].setValue(caption);
            slotBadges[index].setValue(unlocked ? (occupied ? "1/1" : "0/1") : "");
            slotBadges[index].setColor(occupied ? NewYearMenuTheme.TITLE : NewYearMenuTheme.MUTED);
            slotMarkers[index].setEnabled(selected);
            slotMarkers[index].setColor(NewYearMenuTheme.TITLE);
            slots[index].setButtonColor(NewYearMenuTheme.NEUTRAL);
            slots[index].setOutlineGradientColor(selected ? NewYearMenuTheme.TITLE : NewYearMenuTheme.BORDER);
            slots[index].setTooltip(tooltip);
            slots[index].setActiveInstant(available);
        }

        boolean owned = previewId != null && state.getOwned().contains(previewId);

        Integer installedSlot = equippedSlot(previewId);
        String equipText;
        String equipTooltip;

        if (!owned) {
            equipText = NewYearI18n.PATRON_PATRON_MENU_LOCKED;
            equipTooltip = NewYearI18n.PATRON_PATRON_MENU_OBTAIN_FIRST;
        } else if (installedSlot != null) {
            equipText = installedSlot == selectedSlot ? NewYearI18n.PATRON_PATRON_MANAGER_INSTALLED : SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_IN_SLOT, (installedSlot+1));
            equipTooltip = SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_ALREADY_IN_SLOT_TOOLTIP, (installedSlot+1));
        } else {
            equipText = NewYearI18n.PATRON_PATRON_MENU_INSTALL;
            equipTooltip = state.getEquipped().containsKey(selectedSlot) ? SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_REPLACE_TOOLTIP, (selectedSlot+1)) : SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_INSTALL_TOOLTIP, (selectedSlot+1));
        }

        equip.getTextElement().setValue(equipText);
        equip.setTooltip(equipTooltip);
        equip.setActiveInstant(canEquip());

        remove.setTooltip(state.getEquipped().containsKey(selectedSlot) ? NewYearI18n.PATRON_PATRON_MENU_REMOVE_TOOLTIP : NewYearI18n.PATRON_PATRON_MENU_SLOT_EMPTY);
        remove.setActiveInstant(available && state.getUnlockedSlots().contains(selectedSlot) && state.getEquipped().containsKey(selectedSlot));

        roll.getTextElement().setValue(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_SUMMON_ONE, KEY));
        paidRoll.getTextElement().setValue(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_MENU_SUMMON, paidPrice, CRYSTAL));

        roll.setActiveInstant(available && state.getKeys() > 0 && !state.getPatrons().isEmpty());
        paidRoll.setActiveInstant(available && paidPriceReady && !state.getPatrons().isEmpty());
    }

    private boolean canEquip() {
        return !isBusy() && previewId != null && state.getUnlockedSlots().contains(selectedSlot) && state.getOwned().contains(previewId) && equippedSlot(previewId) == null;
    }

    private Integer equippedSlot(String id) {
        if (state == null || id == null) {
            return null;
        }

        for (Map.Entry<Integer, String> entry : state.getEquipped().entrySet()) {
            if (Objects.equals(entry.getValue(), id)) {
                return entry.getKey();
            }
        }

        return null;
    }

    private boolean isBusy() {
        return state == null || pending || rolling || revealHold;
    }

    private PatronPayload.Patron find(String id) {
        if (state == null || id == null) {
            return null;
        }

        for (PatronPayload.Patron patron : state.getPatrons()) {
            if (patron.getId().equals(id)) {
                return patron;
            }
        }

        return null;
    }

    private static Color rarityColor(PatronPayload.Patron patron) {
        if (patron == null) {
            return FROST.clone();
        }

        for (Rarity rarity : Rarity.values()) {
            if (rarity.getColoredDisplayName().equals(patron.getRarity())) {
                Color color = HasRarityElement.fromRarity(rarity);
                return color == null ? Palette.WHITE_86.clone() : color.clone();
            }
        }

        return FROST.clone();
    }

    private static void renderStats(VerticalScrollView<VerticalLayout> scroll, List<String> values, String empty, double width) {
        scroll.clearChildren();

        if (values == null || values.isEmpty()) {
            if (empty != null && !empty.isEmpty()) {
                scroll.addChild(new Text(empty).setScale(0.95).setClientAutoSkip(width / 0.95).setColor(NewYearMenuTheme.MUTED));
            }
            return;
        }

        for (String value : values) {
            scroll.addChild(new Text(value).setScale(1).setClientAutoSkip(width));
        }
    }

    private static int setWrappedName(Text text, String value, double width, double scale) {
        String content = value == null ? "" : value;
        text.setScale(scale);

        Text measure = new Text().setFont(Font.MINECRAFT_FIVE).setScale(1);

        double available = width / scale;
        StringBuilder result = new StringBuilder();
        StringBuilder line = new StringBuilder();
        int lines = 1;

        for (String word : content.split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            measure.setValue(candidate);

            if (line.length() > 0 && measure.getSize().getX() > available) {
                if (result.length() > 0) {
                    result.append('\n');
                }

                result.append(line);
                line.setLength(0);
                lines++;
            }

            if (line.length() > 0) {
                line.append(' ');
            }

            line.append(word);
        }

        if (line.length() > 0) {
            if (result.length() > 0) {
                result.append('\n');
            }

            result.append(line);
        }

        text.setValue(result.toString());
        text.setClientAutoSkip(available);

        return lines;
    }

    private static void play(String sound, float volume, float pitch) {
        if (Enginex.getCurrentScreen() instanceof PatronMenu) {
            SoundPlayer.play(sound, volume * 0.5f, pitch);
        }
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    public void resetState() {
        state = null;
        previewId = null;
        displayedId = null;
        winnerId = null;
        selectedSlot = 0;

        pending = false;
        rolling = false;
        revealHold = false;
        keySoundPlayed = false;

        priceVersion++;
        priceRequestPending = false;
        paidPriceReady = false;
        paidPrice = 149;
        crystalBalance = null;

        nextBalanceRefresh = 0;
        statusExpiresAt = 0;
        animatedRequest = null;
        characterShownAt = 0;
        revealStartedAt = 0;

        sequence.clear();
        switchTimes = new double[0];
        ownedBeforeRoll.clear();
        rollHistoryColors.clear();

        releaseModels();

        previews.clear();
        icons.clear();
        collectionNames.clear();
        collectionRarities.clear();
        collectionBadges.clear();
        collectionChances.clear();
        collectionButtons.clear();

        renderedCatalog = Collections.emptyList();

        portraits.clearChildren();
        collection.clearChildren();
        activeStats.clearChildren();
        previewStats.clearChildren();

        patronName.setValue("");
        patronRarity.setValue("");
        status.setValue("");
        fragments.setValue("");
        headerBalance.setValue("");
        collectionCount.setValue("");

        effectColor = FROST;

        for (Rectangle particle : particles) {
            particle.setAlpha(0);
        }

        rays.setAlpha(0.13);
        outerRays.setAlpha(0.04);
        keyReward.setEnabled(false);
        fragmentProgress.setProgressInstant(0);

        layoutScene(false);
        updateControls();
    }

    private void releaseModels() {
        for (Model model : models) {
            if (model.getModel() != null) {
                model.getModel().resetContext(model.getRenderId());
            }
        }

        models.clear();
    }

    private static final class Model extends UIBedrockModel {
        private final ModelDisplay display;
        private boolean silhouette;

        private Model(ModelDisplay display) {
            super(display.getPath());
            this.display = display;

            setAnimation(display.getAnimation());
            setLight(false);
            setInteractive(false);
        }

        @Override
        public String getForceTexture() {
            return display.getTexturePath();
        }

        @Override
        public void pre(BedrockRenderContext context) {
            super.pre(context);

            if (silhouette) {
                GlStateManager.color(0, 0, 0, 1);
            } else {
                GlStateManager.color(1, 1, 1, 1);
            }
        }

        @Override
        public void post(BedrockRenderContext context) {
            super.post(context);
            GlStateManager.resetColor();
        }
    }
}
