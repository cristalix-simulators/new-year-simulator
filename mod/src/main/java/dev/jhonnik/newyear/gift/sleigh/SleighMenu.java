package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.amount.AmountInput;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class SleighMenu extends AbstractMenu {

    static final String MONEY_ICON = "";

    /** Secondary text: captions and explanations. Light enough to read on the dark plates. */
    private static final Color SECONDARY = TEXT_HOVER;

    private static final String FREE_KEY = "free";
    private static final String LOCKED_KEY = "locked";
    private static final int DELIVERY_TAB = 0;
    private static final SleighUpgradeType[] SLEIGH_UPGRADES = {
            SleighUpgradeType.CAPACITY, SleighUpgradeType.EFFICIENCY, SleighUpgradeType.SPEED, SleighUpgradeType.PRECISION
    };

    private static final double INSET = 14;
    private static final double GAP = 10;
    private static final double BUTTON_GAP = 8;
    private static final double LINE_GAP = 4;
    private static final double LINE = 16;
    private static final double BUTTON_HEIGHT = 38;

    private static final double CONTENT_WIDTH = 1024;
    private static final double PANEL_HEIGHT = 550;
    private static final double INNER_HEIGHT = PANEL_HEIGHT - INSET * 2;
    private static final double LEFT_WIDTH = 380;
    private static final double RIGHT_WIDTH = CONTENT_WIDTH - LEFT_WIDTH - GAP;
    private static final double LEFT_INNER = LEFT_WIDTH - INSET * 2;
    private static final double RIGHT_INNER = RIGHT_WIDTH - INSET * 2;
    private static final double BUTTONS_Y = INNER_HEIGHT - BUTTON_HEIGHT;

    private static final double LIST_Y = INSET + LINE + GAP;
    private static final double LIST_HEIGHT = PANEL_HEIGHT - LIST_Y - INSET;
    /** The scroll bar is drawn 10 to the right of the list and is 4 wide: the list gives up 14 for it. */
    private static final double SCROLL_RESERVE = 14;
    private static final double ROW_HEIGHT = 64;
    private static final double ROW_MARKER_WIDTH = 4;
    private static final double ROW_MARKER_GUTTER = ROW_MARKER_WIDTH + LINE_GAP;
    private static final double ROW_ICON = 48;
    private static final double ROW_TEXT_X = 68;
    private static final double ROW_VALUE_WIDTH = 72;

    private static final double ITEM_FRAME = 60;
    private static final double ITEM_MODEL = 56;
    private static final double ITEM_INSET = 8;
    private static final double ITEM_TEXT_X = ITEM_INSET + ITEM_FRAME + INSET;
    private static final double CANCEL_WIDTH = 140;
    /** The two ways to hand an order in, side by side at the bottom of the order. */
    private static final double WAY_WIDTH = (RIGHT_INNER - CANCEL_WIDTH - GAP - BUTTON_GAP) / 2;
    private static final double ORDER_BODY_Y = LINE + GAP;
    private static final double ORDER_SUMMARY_Y = BUTTONS_Y - GAP - BUTTON_HEIGHT;
    private static final double ORDER_BODY_HEIGHT = ORDER_SUMMARY_Y - GAP - ORDER_BODY_Y;
    private static final double ORDER_BODY_WIDTH = RIGHT_INNER - SCROLL_RESERVE;
    private static final double ROW_INSET = 10;

    private static final double DELIVERY_TOP_HEIGHT = 226;
    private static final double FUEL_WIDTH = 414;
    private static final double DEPARTURE_WIDTH = CONTENT_WIDTH - FUEL_WIDTH - GAP;
    private static final double FUEL_INNER = FUEL_WIDTH - INSET * 2;
    private static final double DEPARTURE_INNER = DEPARTURE_WIDTH - INSET * 2;
    private static final double DEPARTURE_BUTTON_WIDTH = (DEPARTURE_INNER - BUTTON_GAP) / 2;
    private static final double FUEL_BAR_HEIGHT = 16;
    private static final double FUEL_BAR_INSET = 2;
    private static final double UPGRADE_PANEL_HEIGHT = PANEL_HEIGHT - DELIVERY_TOP_HEIGHT - GAP;
    private static final double UPGRADE_WIDTH = CONTENT_WIDTH - INSET * 2 - SCROLL_RESERVE;
    private static final double UPGRADE_LIST_Y = INSET + LINE + GAP;
    private static final double UPGRADE_TILE_WIDTH = (UPGRADE_WIDTH - GAP) / 2;
    private static final double UPGRADE_BUTTON_WIDTH = 126;
    private static final double UPGRADE_TEXT_WIDTH = UPGRADE_TILE_WIDTH - 2 * INSET - UPGRADE_BUTTON_WIDTH - GAP;
    private static final double UPGRADE_LEVEL_WIDTH = 62;
    private static final double UPGRADE_SEGMENT_HEIGHT = 10;
    private static final int UPGRADE_MAX_SEGMENTS = 12;

    private final SleighManager manager;
    private final Map<Button, String> buttonTexts = new IdentityHashMap<>();

    private final Switcher tabs = new Switcher("");
    private final Container deliveryTab = new Container().setSize(new V3(CONTENT_WIDTH, PANEL_HEIGHT));
    private final Container ordersTab = new Container().setSize(new V3(CONTENT_WIDTH, PANEL_HEIGHT));

    // The delivery tab
    private final Text fuelLabel = new Text().setColor(Palette.WHITE);
    private final Text fuelValue = new Text().setOrigin(Relative.TOP_RIGHT).setPos(new V3(FUEL_INNER, 0));
    private final CarvedRectangle fuelFill = new CarvedRectangle().setCarveSize(2).setInteractive(false);
    private final CarvedRectangle fuelPreviewFill = new CarvedRectangle().setCarveSize(2).setInteractive(false);
    private final CarvedRectangle fuel = new CarvedRectangle()
            .setSize(new V3(FUEL_INNER, FUEL_BAR_HEIGHT))
            .setCarveSize(4)
            .setColor(SURFACE_ICON_BACKDROP)
            .addChild(fuelFill, fuelPreviewFill);
    private final Text woodLabel = paragraph(FUEL_INNER - 126).setPos(new V3(INSET, LINE_GAP));
    private final Text woodAmount = new Text()
            .setOrigin(Relative.TOP_RIGHT)
            .setAlign(Relative.TOP_LEFT)
            .setPos(new V3(FUEL_INNER - INSET, LINE_GAP))
            .setInteractive(false);
    private final CarvedRectangle wood = new CarvedRectangle().setSize(new V3(FUEL_INNER, LINE + 2 * LINE_GAP))
            .setCarveSize(4).setColor(NewYearMenuTheme.CARD)
            .addChild(woodLabel, woodAmount);
    private final AmountInput refuelAmount = new AmountInput();
    private final Button refuel;
    private final UIHintElement refuelHint;
    private final Text hint = paragraph(DEPARTURE_INNER - SCROLL_RESERVE);
    private final Button normal;
    private final Button contracted;
    private final List<UpgradeRow> upgradeRows = new ArrayList<>();
    private boolean canRefuel;

    // The orders tab
    private final TitleElement ordersTitle = getTitleElement(NewYearI18n.SLEIGH_ORDERS, LEFT_INNER);
    private final VerticalScrollView<VerticalLayout> list = new VerticalScrollView<>(VerticalLayout.class);
    private final List<Row> rows = new ArrayList<>();
    private List<String> rowKeys = Collections.emptyList();
    private double rowWidth;
    private String selected;
    private final OrderDetails orderDetails = new OrderDetails();
    private final FreeDetails freeDetails = new FreeDetails();
    private final LockedDetails lockedDetails = new LockedDetails();
    private final Text emptyDetails = paragraph(RIGHT_INNER).setColor(SECONDARY)
            .setOriginAndAlign(Relative.CENTER);

    private SleighPayload.View view;
    private boolean canAct;
    /** Whether a flight with the ready orders can start now, and if not, why. */
    private boolean canFlyOrders;
    private String flightBlocker;

    public SleighMenu(SleighManager manager) {
        this.manager = manager;

        Container fuelHeader = new Container()
                .setSize(new V3(FUEL_INNER, LINE))
                .addChild(fuelLabel, fuelValue);
        VerticalLayout gauge = new VerticalLayout()
                .setSpacing(LINE_GAP)
                .addChild(fuelHeader, fuel);

        refuelAmount.setSize(new V3(FUEL_INNER, BUTTON_HEIGHT));
        refuel = button(NewYearI18n.SLEIGH_REFUEL, FUEL_INNER, NewYearMenuTheme.PRIMARY,
                () -> manager.refuel(refuelAmount.getAmount().toInt()));
        refuelAmount.setChangeListener(amount -> updateRefuelPreview());
        VerticalLayout refuelControls = new VerticalLayout().setSpacing(GAP)
                .addChild(refuelAmount, refuel);
        refuelHint = tabHint("fuel", refuelControls, deliveryTab)
                .setText(NewYearI18n.SLEIGH_TUTORIAL_FUEL)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        VerticalLayout fuelBlock = new VerticalLayout()
                .setSpacing(GAP)
                .setPos(new V3(INSET, INSET))
                .addChild(getTitleElement(NewYearI18n.SLEIGH_FUEL, FUEL_INNER), gauge, wood);
        Container fuelActions = new Container()
                .setSize(new V3(FUEL_INNER, BUTTON_HEIGHT * 2 + GAP))
                .setOriginAndAlign(Relative.BOTTOM_LEFT)
                .setPos(new V3(INSET, -INSET))
                .addChild(refuelHint);
        CarvedRectangle fuelPanel = panel(FUEL_WIDTH, DELIVERY_TOP_HEIGHT).addChild(fuelBlock, fuelActions);

        normal = button(NewYearI18n.SLEIGH_GIFT_DELIVERY_BUTTON, DEPARTURE_BUTTON_WIDTH, NewYearMenuTheme.PRIMARY,
                () -> manager.start(false));
        contracted = button(NewYearI18n.SLEIGH_ORDERS_DELIVERY_BUTTON, DEPARTURE_BUTTON_WIDTH, NewYearMenuTheme.PRIMARY,
                () -> manager.start(true));
        NewYearTooltips.text(contracted, this::flightBonusText);
        HorizontalLayout departures = new HorizontalLayout()
                .setSpacing(BUTTON_GAP)
                .addChild(normal, contracted);
        UIHintElement deliveryHint = tabHint("delivery", departures, deliveryTab)
                .setText(NewYearI18n.SLEIGH_TUTORIAL_DELIVERY)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        Container departureActions = new Container()
                .setSize(new V3(DEPARTURE_INNER, BUTTON_HEIGHT))
                .setOriginAndAlign(Relative.BOTTOM_LEFT)
                .setPos(new V3(INSET, -INSET))
                .addChild(deliveryHint);

        VerticalScrollView<VerticalLayout> departureStatus = new VerticalScrollView<>(VerticalLayout.class);
        departureStatus.setSize(new V3(DEPARTURE_INNER - SCROLL_RESERVE,
                DELIVERY_TOP_HEIGHT - 2 * INSET - LINE - BUTTON_HEIGHT - 2 * GAP));
        departureStatus.setPos(new V3(INSET, INSET + LINE + GAP));
        departureStatus.setDisableBarOnInactive(true);
        departureStatus.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        departureStatus.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
        departureStatus.addChild(hint);
        CarvedRectangle departurePanel = panel(DEPARTURE_WIDTH, DELIVERY_TOP_HEIGHT)
                .setPos(new V3(FUEL_WIDTH + GAP, 0))
                .addChild(getTitleElement(NewYearI18n.SLEIGH_DEPARTURE, DEPARTURE_INNER)
                        .setPos(new V3(INSET, INSET)), departureStatus, departureActions);

        VerticalScrollView<VerticalLayout> upgrades = new VerticalScrollView<>(VerticalLayout.class);
        upgrades.setSize(new V3(UPGRADE_WIDTH, UPGRADE_PANEL_HEIGHT - UPGRADE_LIST_Y - INSET));
        upgrades.setPos(new V3(INSET, UPGRADE_LIST_Y));
        upgrades.setDisableBarOnInactive(true);
        upgrades.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        upgrades.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
        upgrades.getLayout().setSpacing(BUTTON_GAP);
        for (int i = 0; i < SLEIGH_UPGRADES.length; i += 2) {
            HorizontalLayout pair = new HorizontalLayout().setSpacing(GAP);
            for (int column = i; column < Math.min(i + 2, SLEIGH_UPGRADES.length); column++) {
                UpgradeRow upgrade = new UpgradeRow(SLEIGH_UPGRADES[column]);
                pair.addChild(upgrade.plate);
                upgradeRows.add(upgrade);
            }
            upgrades.addChild(pair);
        }
        CarvedRectangle upgradesPanel = panel(CONTENT_WIDTH, UPGRADE_PANEL_HEIGHT)
                .setPos(new V3(0, DELIVERY_TOP_HEIGHT + GAP))
                .addChild(getTitleElement(NewYearI18n.SLEIGH_UPGRADES, CONTENT_WIDTH - 2 * INSET)
                                .setPos(new V3(INSET, INSET)), upgrades);
        deliveryTab.addChild(fuelPanel, departurePanel, upgradesPanel);

        // The orders tab: the list on the left, the selected entry on the right.
        list.setSize(new V3(LEFT_INNER, LIST_HEIGHT));
        list.setDisableBarOnInactive(true);
        list.getLayout().setSpacing(BUTTON_GAP);
        list.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        list.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
        CarvedRectangle listPanel = panel(LEFT_WIDTH).addChild(
                ordersTitle.setPos(new V3(INSET, INSET)),
                list.setPos(new V3(INSET, LIST_Y)));
        UIHintElement ordersHint = tabHint("orders", listPanel, ordersTab)
                .setText(NewYearI18n.SLEIGH_TUTORIAL_ORDERS)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        Container detailsContent = new Container()
                .setSize(new V3(RIGHT_INNER, INNER_HEIGHT))
                .setPos(new V3(INSET, INSET))
                .addChild(orderDetails.root, freeDetails.root, lockedDetails.root, emptyDetails);
        emptyDetails.setValue(NewYearI18n.SLEIGH_NO_ORDERS);
        CarvedRectangle detailsPanel = panel(RIGHT_WIDTH)
                .setPos(new V3(LEFT_WIDTH + GAP, 0))
                .addChild(detailsContent);

        ordersTab.addChild(ordersHint, detailsPanel);

        tabs.registerEvent(SwitcherUpdateEvent.class, event -> showTab(event.getIndex() == DELIVERY_TAB));
        Container body = new Container()
                .setSize(new V3(CONTENT_WIDTH, PANEL_HEIGHT))
                .addChild(deliveryTab, ordersTab);
        getRootElement().addChild(tabs, body);
        setHeader(NewYearI18n.SLEIGH_MENU_TITLE);

        TutorialSequence tutorial = new TutorialSequence("new-year-sleigh", refuelHint, deliveryHint, ordersHint);
        addTutorialSequence(tutorial);
        setInfoSequence(tutorial);
    }

    /** A tutorial hint that only shows while its tab is open. */
    private static UIHintElement tabHint(String key, AbstractElement<?> target, Container tab) {
        return new UIHintElement(key, target) {
            @Override
            public boolean isAvailable() {
                return super.isAvailable() && tab.isEnabled();
            }
        };
    }

    /**
     * Sets the tabs before the menu opens: both at the sleigh, the delivery one first, each half of the width; only
     * the orders otherwise.
     */
    void prepare(boolean delivery) {
        tabs.setEnabled(delivery);
        if (delivery) {
            tabs.setNames(TextUtil.getLocalizedText(NewYearI18n.SLEIGH_TAB_DELIVERY),
                    TextUtil.getLocalizedText(NewYearI18n.SLEIGH_TAB_ORDERS));
            for (Switcher.SwitcherElement tab : tabs.getSwitcherElements()) {
                tab.setSize(new V3(CONTENT_WIDTH / 2, BUTTON_HEIGHT));
            }
            tabs.setSize(new V3(CONTENT_WIDTH, BUTTON_HEIGHT));
            tabs.setSelectedInstant(DELIVERY_TAB, false);
        }
        showTab(delivery);
    }

    private void showTab(boolean delivery) {
        deliveryTab.setEnabled(delivery);
        ordersTab.setEnabled(!delivery);
    }

    private static CarvedRectangle panel(double width) {
        return panel(width, PANEL_HEIGHT);
    }

    private static CarvedRectangle panel(double width, double height) {
        return new CarvedRectangle()
                .setSize(new V3(width, height))
                .setCarveSize(6)
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER);
    }

    private static Text sectionLabel(String text) {
        return new Text(text).setFont(Font.MINECRAFT_FIVE)
                .setColor(NewYearMenuTheme.TITLE).setInteractive(false);
    }

    /** A text of the default font that wraps at the width. */
    private static Text paragraph(double width) {
        return new Text()
                .setAutoSkip(width)
                .setInteractive(false);
    }

    private Button button(String text, double width, ButtonColor color, Runnable action) {
        Button button = new Button()
                .setText(text)
                .setSize(new V3(width, BUTTON_HEIGHT))
                .setButtonColor(color);
        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (!manager.isPending()) {
                action.run();
            }
        });
        return button;
    }

    public void render(SleighPayload.View view) {
        this.view = view;
        boolean stationAllowed = !view.isRequireNearStation() || view.isNearStation();
        canAct = !view.isFlying() && stationAllowed;

        renderDelivery(view, stationAllowed);

        ordersTitle.setTitle(SimulatorI18n.of(NewYearI18n.SLEIGH_ORDERS, view.getOrders().size(), view.getSlots()));
        renderList(view);
        renderDetails(view);
    }

    private void renderDelivery(SleighPayload.View view, boolean stationAllowed) {
        renderFuel(view, canAct);

        boolean hasFuel = view.isUnlimitedFuel() || view.getFuel() > 0;
        boolean departureAllowed = view.isNight() || view.isGuideDepartureAllowed();
        long ready = view.getOrders().stream().filter(SleighPayload.OrderView::isReady).count();
        boolean canDeliver = canAct && departureAllowed && hasFuel;
        boolean canDeliverOrders = canAct && view.isNight() && hasFuel && ready > 0;
        canFlyOrders = canDeliverOrders;
        setActionActive(normal, canDeliver);
        setActionActive(contracted, canDeliverOrders);
        setTextIfChanged(contracted, ready > 0
                ? SimulatorI18n.of(NewYearI18n.SLEIGH_ORDERS_DELIVERY_READY_BUTTON, ready)
                : NewYearI18n.SLEIGH_ORDERS_DELIVERY_BUTTON);
        // The last message of the server comes first; without one, what keeps the sleigh on the ground, as a warning.
        String blocker = !stationAllowed ? NewYearI18n.SLEIGH_APPROACH_STATION
                : !departureAllowed || !view.isNight() && ready > 0 ? NewYearI18n.SLEIGH_NIGHT_DEPARTURE
                : !hasFuel ? NewYearI18n.SLEIGH_INSUFFICIENT_DEPARTURE_FUEL
                : ready == 0 ? NewYearI18n.SLEIGH_CRAFT_ORDER_GIFT
                : null;
        flightBlocker = blocker;
        String message = view.getMessage();
        boolean hasMessage = message != null && !message.isEmpty();
        showLine(hint, hasMessage ? message : blocker == null ? flightBonusText() : blocker);
        hint.setColor(hasMessage || blocker == null ? SECONDARY : Palette.YELLOW_LIGHT);

        for (UpgradeRow row : upgradeRows) {
            row.update(upgrade(view, row.type));
        }
    }

    private void renderFuel(SleighPayload.View view, boolean available) {
        int maxRefuel = view.getMaxRefuelWood();
        canRefuel = available && !view.isUnlimitedFuel() && view.getFuel() < view.getCapacity() && maxRefuel > 0;
        refuelHint.setEnabled(!view.isUnlimitedFuel());
        refuelAmount.setMax(new BigNumber(maxRefuel));
        refuelAmount.setInteractive(canRefuel);
        int amount = refuelAmount.getAmount().toInt();
        int clamped = Math.min(maxRefuel, Math.max(1, amount));
        if (amount != clamped) {
            refuelAmount.setAmount(new BigNumber(clamped));
        }
        updateRefuelPreview();

        BigNumber availableWood = view.getAvailableWood();
        wood.setEnabled(!view.isUnlimitedFuel());
        setTextIfChanged(woodLabel, SimulatorI18n.of(NewYearI18n.SLEIGH_WOOD_LEVEL, view.getWoodLevel()));
        setTextIfChanged(woodAmount, availableWood == null ? "\u2014"
                : SimulatorI18n.of(NewYearI18n.SLEIGH_WOOD_COUNT, availableWood.getFormatted()));
        double woodHeight = Math.max(LINE, woodLabel.getSizeY()) + 2 * LINE_GAP;
        if (wood.getSizeY() != woodHeight) {
            wood.setSize(new V3(FUEL_INNER, woodHeight));
        }
    }

    private static SleighPayload.UpgradeView upgrade(SleighPayload.View view, SleighUpgradeType type) {
        for (SleighPayload.UpgradeView upgrade : view.getUpgrades()) {
            if (upgrade.getType() == type) {
                return upgrade;
            }
        }
        return null;
    }

    /**
     * The list holds the orders, then the free slot while one waits for an order, then the slot to buy. It is
     * rebuilt only when these entries change, so a hovered row keeps its state. The rows take the whole width and
     * give room to the scroll bar only when they do not fit.
     */
    private void renderList(SleighPayload.View view) {
        List<String> keys = new ArrayList<>();
        for (SleighPayload.OrderView order : view.getOrders()) {
            keys.add(order.getId().toString());
        }
        if (view.getOrders().size() < view.getSlots()) {
            keys.add(FREE_KEY);
        }
        if (view.getNextSlots() > 0 && view.getSlotUpgradeCost() != null) {
            keys.add(LOCKED_KEY);
        }
        if (!keys.contains(selected)) {
            selected = keys.isEmpty() ? null : keys.get(0);
        }

        if (!keys.equals(rowKeys)) {
            rowKeys = keys;
            rowWidth = LEFT_INNER - SCROLL_RESERVE - ROW_MARKER_GUTTER;
            double progress = list.getScrollProgress();
            list.setSize(new V3(rowWidth + ROW_MARKER_GUTTER, LIST_HEIGHT));
            list.clearChildren();
            rows.clear();
            for (String key : keys) {
                Row row = new Row(key, order(view, key));
                rows.add(row);
                list.addChild(row.root);
            }
            list.setScrollProgress(progress);
        }

        for (Row row : rows) {
            row.update(view);
        }
    }

    private void renderDetails(SleighPayload.View view) {
        SleighPayload.OrderView order = order(view, selected);
        orderDetails.root.setEnabled(order != null);
        freeDetails.root.setEnabled(FREE_KEY.equals(selected));
        lockedDetails.root.setEnabled(LOCKED_KEY.equals(selected));
        emptyDetails.setEnabled(selected == null);
        if (order != null) {
            orderDetails.update(order);
        } else if (FREE_KEY.equals(selected)) {
            freeDetails.update();
        } else if (LOCKED_KEY.equals(selected)) {
            lockedDetails.update(view);
        }
    }

    private void select(String key) {
        if (Objects.equals(selected, key)) {
            return;
        }
        selected = key;
        if (view != null) {
            render(view);
        }
    }

    private static SleighPayload.OrderView order(SleighPayload.View view, String key) {
        if (key == null) {
            return null;
        }
        for (SleighPayload.OrderView order : view.getOrders()) {
            if (order.getId().toString().equals(key)) {
                return order;
            }
        }
        return null;
    }

    /** The free slot counts down to the next order: shortly in its row, in full on its page. */
    void updateCountdown(SleighPayload.View view, long sinceUpdate) {
        // The order timer runs faster with the perk and the stat; the real time left is its time over its rate.
        double rate = view.getOrderTimerRate();
        boolean waiting = rate > 0;
        long seconds = waiting ? (long) Math.ceil(Math.max(0, view.getNextOrderMillis() / rate - sinceUpdate) / 1000) : 0;
        for (Row row : rows) {
            if (FREE_KEY.equals(row.key)) {
                setTextIfChanged(row.subtitle, waiting
                        ? SimulatorI18n.of(NewYearI18n.SLEIGH_NEXT_ORDER_SHORT, seconds)
                        : NewYearI18n.SLEIGH_NO_ORDERS);
            }
        }
        setTextIfChanged(freeDetails.countdown, waiting
                ? SimulatorI18n.of(NewYearI18n.SLEIGH_NEXT_ORDER, seconds)
                : NewYearI18n.SLEIGH_NO_ORDERS);
    }

    /** How a flight with orders pays more, shown on the button that starts one. */
    private String flightBonusText() {
        SleighPayload.View shown = view;
        if (shown == null || shown.getMaximumFlightBonus() <= 0) {
            return "";
        }
        return SimulatorI18n.of(NewYearI18n.SLEIGH_FLIGHT_BONUS_INFO,
                percent(shown.getFlightBonusPerDelivery()), percent(shown.getMaximumFlightBonus()));
    }

    private static long percent(double fraction) {
        return Math.round(fraction * 100);
    }

    private static void showLine(Text line, String value) {
        boolean present = value != null && !value.isEmpty();
        setTextIfChanged(line, present ? value : "");
        line.setEnabled(present);
    }

    private static void setTextIfChanged(Text text, String value) {
        if (!Objects.equals(text.getValue(), value)) {
            text.setValue(value);
        }
    }

    /** Buttons localize their text, so the value last given to each is kept to compare with. */
    private void setTextIfChanged(Button button, String value) {
        if (!Objects.equals(buttonTexts.put(button, value), value)) {
            button.setText(value);
        }
    }

    private void updateRefuelPreview() {
        int amount = refuelAmount.getAmount().toInt();
        setActionActive(refuel, canRefuel && amount > 0);
        if (view == null) {
            return;
        }
        double capacity = Math.max(0, view.getCapacity());
        boolean unlimited = view.isUnlimitedFuel();
        double current = Math.max(0, Math.min(capacity, view.getFuel()));
        double added = unlimited ? 0 : Math.min(capacity - current, amount * Math.max(0, view.getFuelPerWood()));
        double fraction = unlimited ? 1 : capacity > 0 ? current / capacity : 0;
        double innerWidth = FUEL_INNER - FUEL_BAR_INSET * 2;
        double height = FUEL_BAR_HEIGHT - FUEL_BAR_INSET * 2;
        double filledWidth = fraction * innerWidth;
        double previewWidth = added <= 0 ? 0 : added / capacity * innerWidth;
        Color fill = fraction < 0.5
                ? Palette.RED.lerpRGB(Palette.YELLOW, fraction * 2)
                : Palette.YELLOW.lerpRGB(Palette.GREEN, (fraction - 0.5) * 2);
        Color storedColor = fill.lerpRGB(NewYearMenuTheme.CARD, 0.40);
        Color previewColor = Palette.GREEN_LIGHT.lerpRGB(NewYearMenuTheme.CARD, 0.28);
        boolean hasStored = filledWidth > 0;
        boolean hasPreview = previewWidth > 0;
        fuelFill.setPos(new V3(FUEL_BAR_INSET, FUEL_BAR_INSET))
                .setSize(new V3(filledWidth, height))
                .setCarveCorners(true, !hasPreview, !hasPreview, true)
                .setColor(storedColor).setOutlineColor(storedColor.alpha(0)).setEnabled(hasStored);
        fuelPreviewFill.setPos(new V3(FUEL_BAR_INSET + filledWidth, FUEL_BAR_INSET))
                .setSize(new V3(previewWidth, height))
                .setCarveCorners(!hasStored, true, true, !hasStored)
                .setColor(previewColor).setOutlineColor(previewColor.alpha(0)).setEnabled(hasPreview);

        String label = TextUtil.getLocalizedText(NewYearI18n.SLEIGH_FUEL_STOCK);
        if (added > 0) {
            label += " \u00A7a(+" + formatFuel(added) + ")";
        } else if (amount > 0 && current < capacity && view.getFuelPerWood() <= 0) {
            label += " (\u2014)";
        }
        setTextIfChanged(fuelLabel, label);
        setTextIfChanged(fuelValue, unlimited ? NewYearI18n.SLEIGH_UNLIMITED_FUEL
                : formatFuel(current) + " / " + formatFuel(capacity));
    }

    private static String formatFuel(double value) {
        return String.format(Locale.ROOT, "%.2f", value).replaceAll("\\.?0+$", "");
    }

    private static void setActionActive(Button button, boolean available) {
        if (button.isActive() != available) {
            button.setActiveInstant(available);
        }
        button.setInteractive(available);
    }

    private static CompoundDisplay model(ModelDisplay display, double size) {
        CompoundDisplay model = new CompoundDisplay()
                .setSize(new V3(size, size))
                .setOriginAndAlign(Relative.CENTER);
        if (display != null) {
            model.apply(display);
        }
        return model;
    }

    private static CarvedRectangle iconFrame(double size) {
        return new CarvedRectangle()
                .setSize(new V3(size, size))
                .setCarveSize(2)
                .setColor(SURFACE_ICON_BACKDROP)
                .setInteractive(false);
    }

    private static void setRarityOutline(CarvedRectangle frame, Rarity rarity) {
        Color color = rarity == null || rarity == Rarity.COMMON ? null : HasRarityElement.fromRarity(rarity);
        frame.setOutlineColor(color == null ? SURFACE_ICON_BACKDROP.alpha(0) : color);
    }

    private static String kindName(SleighPayload.OrderView order) {
        return order.getKind() == SleighOrderKind.NAMED ? NewYearI18n.SLEIGH_KIND_NAMED : NewYearI18n.SLEIGH_KIND_REGULAR;
    }

    private static String orderBonus(SleighPayload.OrderView order) {
        int met = (order.isToyRarityMet() ? 1 : 0) + (order.isConditionMet() ? 1 : 0) + (order.isWeightMet() ? 1 : 0);
        double bonus = order.getBonus() + (order.isReady() ? order.getStarBonus() * met : 0);
        return SimulatorI18n.of(NewYearI18n.SLEIGH_PERCENT, percent(bonus));
    }

    private static String money(BigNumber amount) {
        return amount.getFormatted() + " " + MONEY_ICON;
    }

    private final class UpgradeRow {

        private final SleighUpgradeType type;
        private final CarvedRectangle plate = new CarvedRectangle()
                .setCarveSize(4)
                .setColor(NewYearMenuTheme.CARD);
        private final Text name = paragraph(UPGRADE_TILE_WIDTH - 2 * INSET - UPGRADE_LEVEL_WIDTH - GAP);
        private final Text level = new Text().setColor(SECONDARY)
                .setOrigin(Relative.TOP_RIGHT)
                .setPos(new V3(UPGRADE_TILE_WIDTH - 2 * INSET, 0)).setInteractive(false);
        private final Container heading = new Container().setSize(new V3(UPGRADE_TILE_WIDTH - 2 * INSET, LINE))
                .addChild(name, level);
        private final HorizontalLayout progress = new HorizontalLayout().setSpacing(LINE_GAP);
        private final List<CarvedRectangle> segments = new ArrayList<>();
        private final Text current = new Text().setColor(SECONDARY).setInteractive(false);
        private final Text transition = new Text("\uE430").setColor(SECONDARY).setInteractive(false);
        private final Text next = new Text().setInteractive(false);
        private final HorizontalLayout effect = new HorizontalLayout().setSpacing(BUTTON_GAP)
                .addChild(current, transition, next);
        private final VerticalLayout copy;
        private final Button buy;
        private SleighPayload.UpgradeView shown;

        private UpgradeRow(SleighUpgradeType type) {
            this.type = type;
            copy = new VerticalLayout().setSpacing(LINE_GAP).setPos(new V3(INSET, INSET))
                    .addChild(heading, progress);
            buy = button("", UPGRADE_BUTTON_WIDTH, NewYearMenuTheme.PRIMARY, this::confirmBuy);
            buy.setOriginAndAlign(Relative.BOTTOM_RIGHT).setPos(new V3(-INSET, -INSET));
            effect.setOriginAndAlign(Relative.BOTTOM_LEFT).setPos(new V3(INSET, -INSET - 10));
            Rectangle divider = new Rectangle().setSize(new V3(UPGRADE_TILE_WIDTH - 2 * INSET, 2))
                    .setColor(SURFACE_DIVIDER).setInteractive(false)
                    .setOriginAndAlign(Relative.BOTTOM_LEFT).setPos(new V3(INSET, -INSET - BUTTON_HEIGHT - LINE_GAP));
            plate.addChild(copy, divider, effect, buy);
            NewYearTooltips.text(plate, this::tooltip);
            NewYearTooltips.text(buy, this::tooltip);
        }

        private String title() {
            switch (type) {
                case CAPACITY:
                    return NewYearI18n.SLEIGH_UPGRADE_CAPACITY;
                case EFFICIENCY:
                    return NewYearI18n.SLEIGH_UPGRADE_EFFICIENCY;
                case SPEED:
                    return NewYearI18n.SLEIGH_UPGRADE_SPEED;
                default:
                    return NewYearI18n.SLEIGH_UPGRADE_PRECISION;
            }
        }

        private String tooltip() {
            SleighPayload.UpgradeView upgrade = shown;
            if (upgrade == null) {
                return "";
            }
            String description;
            switch (type) {
                case CAPACITY:
                    description = NewYearI18n.SLEIGH_UPGRADE_CAPACITY_TOOLTIP;
                    break;
                case EFFICIENCY:
                    description = NewYearI18n.SLEIGH_UPGRADE_EFFICIENCY_TOOLTIP;
                    break;
                case SPEED:
                    description = NewYearI18n.SLEIGH_UPGRADE_SPEED_TOOLTIP;
                    break;
                default:
                    description = NewYearI18n.SLEIGH_UPGRADE_PRECISION_TOOLTIP;
                    break;
            }
            String currentValue = TextUtil.getLocalizedText(NewYearI18n.SLEIGH_UPGRADE_NOW) + " "
                    + TextUtil.getLocalizedText(bonus(upgrade.getCurrent()));
            String nextValue = upgrade.getCost() == null
                    ? TextUtil.getLocalizedText(NewYearI18n.SLEIGH_UPGRADE_MAXIMUM)
                    : TextUtil.getLocalizedText(NewYearI18n.SLEIGH_UPGRADE_NEXT) + " "
                            + TextUtil.getLocalizedText(bonus(upgrade.getNext()));
            return TextUtil.getLocalizedText(title()) + "\n" + TextUtil.getLocalizedText(description)
                    + "\n\n" + currentValue + "\n" + nextValue;
        }

        /** Extra fuel for the tank, a share in percent for the others; nothing before the first level. */
        private String bonus(double value) {
            if (value <= 0) {
                return type == SleighUpgradeType.CAPACITY ? "0" : "0%";
            }
            return type == SleighUpgradeType.CAPACITY
                    ? SimulatorI18n.of(NewYearI18n.SLEIGH_UPGRADE_FUEL_BONUS, Math.round(value))
                    : SimulatorI18n.of(NewYearI18n.SLEIGH_PERCENT, percent(value));
        }

        private void update(SleighPayload.UpgradeView upgrade) {
            shown = upgrade;
            boolean present = upgrade != null && upgrade.getMaximumLevel() > 0;
            plate.setEnabled(present);
            if (!present) {
                return;
            }
            boolean maximum = upgrade.getCost() == null;
            setTextIfChanged(name, title());
            setTextIfChanged(level, SimulatorI18n.of(NewYearI18n.SLEIGH_UPGRADE_LEVEL,
                    upgrade.getLevel(), upgrade.getMaximumLevel()));
            heading.setSize(new V3(UPGRADE_TILE_WIDTH - 2 * INSET, Math.max(LINE, name.getSizeY())));
            updateSegments(upgrade.getLevel(), upgrade.getMaximumLevel());
            setTextIfChanged(current, bonus(upgrade.getCurrent()));
            transition.setEnabled(!maximum);
            next.setColor(upgrade.getNext() > upgrade.getCurrent() ? Palette.GREEN_LIGHT : Palette.WHITE);
            showLine(next, maximum ? null : bonus(upgrade.getNext()));
            double header = heading.getSizeY() + LINE_GAP + UPGRADE_SEGMENT_HEIGHT;
            double footer = Math.max(BUTTON_HEIGHT, effect.getSizeY() + 10);
            double height = Math.ceil((2 * INSET + header + GAP + 2 + footer) / 2) * 2;
            if (plate.getSizeX() != UPGRADE_TILE_WIDTH || plate.getSizeY() != height) {
                plate.setSize(new V3(UPGRADE_TILE_WIDTH, height));
            }

            buy.setEnabled(!maximum);
            setTextIfChanged(buy, maximum ? "" : money(upgrade.getCost()));
            setActionActive(buy, canAct && !maximum && upgrade.isAffordable());
        }

        private void updateSegments(int level, int maximum) {
            int count = Math.min(maximum, UPGRADE_MAX_SEGMENTS);
            if (segments.size() != count) {
                progress.clearChildren();
                segments.clear();
                double width = UPGRADE_TILE_WIDTH - 2 * INSET - (count - 1) * LINE_GAP;
                double segmentWidth = Math.floor(width / count / 2) * 2;
                for (int i = 0; i < count; i++) {
                    CarvedRectangle segment = new CarvedRectangle()
                            .setSize(new V3(i == count - 1 ? width - i * segmentWidth : segmentWidth,
                                    UPGRADE_SEGMENT_HEIGHT))
                            .setCarveSize(2).setInteractive(false);
                    segments.add(segment);
                    progress.addChild(segment);
                }
            }
            int filled = (int) ((long) level * count / maximum);
            for (int i = 0; i < count; i++) {
                segments.get(i).setColor(i < filled ? NewYearMenuTheme.TITLE : SURFACE_ICON_BACKDROP);
            }
        }

        private void confirmBuy() {
            SleighPayload.UpgradeView upgrade = shown;
            if (upgrade == null || upgrade.getCost() == null) {
                return;
            }
            confirm(SimulatorI18n.of(NewYearI18n.SLEIGH_UPGRADE_CONFIRM, TextUtil.getLocalizedText(title()),
                    money(upgrade.getCost())), confirmed -> {
                if (confirmed && !manager.isPending()) {
                    manager.upgrade(type);
                }
            });
        }
    }

    /**
     * A row of the order list: the icon in its frame, the title and the secondary subtitle. A ready order shows a
     * short green badge, the selected row an outline.
     */
    private final class Row {

        private final String key;
        private final Container root = new Container().setSize(new V3(rowWidth + ROW_MARKER_GUTTER, ROW_HEIGHT));
        private final Button button;
        private final CarvedRectangle selection;
        private final Rectangle readyMarker = new Rectangle().setColor(Palette.GREEN_LIGHT)
                .setOriginAndAlign(Relative.LEFT).setInteractive(false).setEnabled(false);
        private final Text title = paragraph(rowWidth - ROW_TEXT_X - ROW_INSET - ROW_VALUE_WIDTH)
                .setPos(new V3(ROW_TEXT_X, ROW_INSET));
        private final Text subtitle = paragraph(rowWidth - ROW_TEXT_X - ROW_INSET - ROW_VALUE_WIDTH)
                .setColor(SECONDARY);
        private final Text bonus = new Text().setColor(Palette.GREEN_LIGHT)
                .setOrigin(Relative.TOP_RIGHT).setPos(new V3(rowWidth - ROW_INSET, ROW_INSET))
                .setInteractive(false);
        private final Text badge = sectionLabel(NewYearI18n.SLEIGH_READY_BADGE)
                .setColor(Palette.GREEN_LIGHT)
                .setOrigin(Relative.TOP_RIGHT)
                .setInteractive(false)
                .setEnabled(false);

        private Row(String key, SleighPayload.OrderView order) {
            this.key = key;
            button = new Button()
                    .setSize(new V3(rowWidth, ROW_HEIGHT))
                    .setPos(new V3(ROW_MARKER_GUTTER, 0))
                    .setCarveSize(4)
                    .setButtonColor(NewYearMenuTheme.SELECTABLE);
            selection = new CarvedRectangle()
                    .setSize(new V3(rowWidth, ROW_HEIGHT))
                    .setCarveSize(4)
                    .setColor(NewYearMenuTheme.TITLE.alpha(0.01))
                    .setOutlineColor(NewYearMenuTheme.TITLE)
                    .setInteractive(false)
                    .setEnabled(false);
            CarvedRectangle icon = iconFrame(ROW_ICON).setOriginAndAlign(Relative.LEFT).setPos(new V3(ROW_INSET, 0));
            if (order != null) {
                setRarityOutline(icon, order.getRarity());
                icon.addChild(model(order.getGiftModel(), 44));
            } else if (FREE_KEY.equals(key)) {
                icon.addChild(
                        new Rectangle().setSize(new V3(16, 4)).setOriginAndAlign(Relative.CENTER).setColor(Palette.WHITE),
                        new Rectangle().setSize(new V3(4, 16)).setOriginAndAlign(Relative.CENTER).setColor(Palette.WHITE));
            } else {
                icon.addChild(new Image(SimulatorTexture.LOCK)
                        .setSize(new V3(24, 24))
                        .setOriginAndAlign(Relative.CENTER)
                        .setInteractive(false));
            }
            button.addChild(icon, title, subtitle, bonus, badge, selection);
            root.addChild(readyMarker, button);
            button.registerEvent(ButtonLeftActionEvent.class, event -> select(key));
        }

        private void update(SleighPayload.View view) {
            SleighPayload.OrderView order = order(view, key);
            boolean ready = order != null && order.isReady();
            boolean selectedRow = key.equals(selected);
            selection.setEnabled(selectedRow);
            readyMarker.setEnabled(ready);
            showLine(bonus, order == null ? null : orderBonus(order));
            if (order != null) {
                setTextIfChanged(title, order.getGiftName());
                setTextIfChanged(subtitle, kindName(order));
                badge.setEnabled(order.isReady());
            } else if (FREE_KEY.equals(key)) {
                setTextIfChanged(title, NewYearI18n.SLEIGH_FREE_SLOT);
            } else if (view.getSlotUpgradeCost() != null) {
                setTextIfChanged(title, NewYearI18n.SLEIGH_NEW_SLOT);
                setTextIfChanged(subtitle, money(view.getSlotUpgradeCost()));
            }
            double subtitleY = ROW_INSET + Math.max(LINE, title.getSizeY()) + LINE_GAP;
            subtitle.setPos(new V3(ROW_TEXT_X, subtitleY));
            badge.setPos(new V3(rowWidth - ROW_INSET, subtitleY));
            double height = Math.max(ROW_HEIGHT, subtitleY + Math.max(LINE, subtitle.getSizeY()) + ROW_INSET);
            if (readyMarker.getSizeY() != height - 2 * LINE_GAP) {
                readyMarker.setSize(new V3(ROW_MARKER_WIDTH, height - 2 * LINE_GAP));
            }
            if (button.getSizeY() != height) {
                button.setSize(new V3(rowWidth, height));
                selection.setSize(new V3(rowWidth, height));
                root.setSize(new V3(rowWidth + ROW_MARKER_GUTTER, height));
            }
        }
    }

    /** One thing an order asks for: its model in a frame, its name and a secondary caption under it. */
    private static final class Item {

        private final CarvedRectangle root = new CarvedRectangle().setCarveSize(4)
                .setColor(NewYearMenuTheme.CARD);
        private final CarvedRectangle frame = iconFrame(ITEM_FRAME)
                .setOriginAndAlign(Relative.LEFT).setPos(new V3(ITEM_INSET, 0));
        private final Text name = paragraph(ORDER_BODY_WIDTH - ITEM_TEXT_X - INSET);
        private final Text caption = paragraph(ORDER_BODY_WIDTH - ITEM_TEXT_X - INSET).setColor(SECONDARY);
        private String tooltip = "";

        private Item() {
            NewYearTooltips.text(frame, () -> tooltip);
            root.addChild(frame, name, caption);
        }

        private void show(ModelDisplay display, String value, Rarity rarity, String captionKey) {
            frame.clearChildren();
            frame.addChild(model(display, ITEM_MODEL));
            setRarityOutline(frame, rarity);
            tooltip = value;
            name.setValue(value);
            caption.setValue(captionKey);
            double nameHeight = Math.max(LINE, name.getSizeY());
            double block = nameHeight + LINE_GAP + Math.max(LINE, caption.getSizeY());
            double height = Math.ceil((Math.max(ITEM_FRAME, block) + 2 * ITEM_INSET) / 2) * 2;
            double y = (height - block) / 2;
            name.setPos(new V3(ITEM_TEXT_X, y));
            caption.setPos(new V3(ITEM_TEXT_X, y + nameHeight + LINE_GAP));
            root.setSize(new V3(ORDER_BODY_WIDTH, height));
        }
    }

    /**
     * The selected order, read from top to bottom: its kind as the title with the cancel beside it, the gift and the
     * toy it asks for, the wishes with their extra pay, the extra pay of the order, and at the bottom the two ways to
     * hand it in. The scroll view keeps the requirements clear of the payout and actions.
     */
    private final class OrderDetails {

        private final Container root = new Container().setSize(new V3(RIGHT_INNER, INNER_HEIGHT));
        private final TitleElement title = getTitleElement(NewYearI18n.SLEIGH_KIND_REGULAR, RIGHT_INNER);
        private final VerticalScrollView<VerticalLayout> details = new VerticalScrollView<>(VerticalLayout.class);
        private final Item gift = new Item();
        private final Item toy = new Item();
        private final TitleElement wishesTitle = getTitleElement(NewYearI18n.SLEIGH_WISHES, ORDER_BODY_WIDTH);
        private final List<WishLine> wishLines = new ArrayList<>();
        private final Text flightInfo = paragraph(ORDER_BODY_WIDTH).setColor(SECONDARY);

        private final Text bonusLabel = sectionLabel(NewYearI18n.SLEIGH_BONUS_LABEL)
                .setOriginAndAlign(Relative.LEFT).setPos(new V3(INSET, 0));
        private final Text bonusValue = new Text().setOriginAndAlign(Relative.RIGHT)
                .setPos(new V3(-INSET, 0)).setInteractive(false);
        private final Button cancel;
        private final Button handIn;
        private final Button flight;
        private String shown;
        private boolean orderReady;

        private OrderDetails() {
            VerticalLayout wishes = new VerticalLayout().setSpacing(BUTTON_GAP);
            for (int i = 0; i < 3; i++) {
                WishLine line = new WishLine();
                wishLines.add(line);
                wishes.addChild(line.root);
            }
            details.setSize(new V3(ORDER_BODY_WIDTH, ORDER_BODY_HEIGHT));
            details.setPos(new V3(0, ORDER_BODY_Y));
            details.setDisableBarOnInactive(true);
            details.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
            details.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
            details.getLayout().setSpacing(GAP);
            details.addChild(gift.root, toy.root, wishesTitle, wishes, flightInfo);
            cancel = button(NewYearI18n.SLEIGH_CANCEL, CANCEL_WIDTH, REMOVE_BUTTON, this::confirmCancel);
            cancel.setOriginAndAlign(Relative.BOTTOM_LEFT);

            CarvedRectangle payout = new CarvedRectangle().setSize(new V3(RIGHT_INNER, BUTTON_HEIGHT))
                    .setPos(new V3(0, ORDER_SUMMARY_Y))
                    .setCarveSize(4)
                    .setColor(NewYearMenuTheme.CARD)
                    .addChild(bonusLabel, bonusValue);

            handIn = button(NewYearI18n.SLEIGH_CRAFT, WAY_WIDTH, NewYearMenuTheme.PRIMARY, () -> {
                if (shown != null) {
                    manager.handIn(UUID.fromString(shown));
                }
            });
            handIn.setOriginAndAlign(Relative.BOTTOM_RIGHT).setPos(new V3(-WAY_WIDTH - BUTTON_GAP, 0));
            NewYearTooltips.text(handIn, NewYearI18n.SLEIGH_HAND_IN_TOOLTIP);
            flight = button(NewYearI18n.SLEIGH_FLIGHT_BUTTON, WAY_WIDTH, NewYearMenuTheme.PRIMARY, () -> manager.start(true));
            flight.setOriginAndAlign(Relative.BOTTOM_RIGHT);
            NewYearTooltips.text(flight, () -> !orderReady ? NewYearI18n.SLEIGH_CRAFT_ORDER_GIFT
                    : !canFlyOrders && flightBlocker != null ? flightBlocker : flightBonusText());

            root.addChild(title, cancel, details, payout, handIn, flight);
        }

        private void confirmCancel() {
            String id = shown;
            if (id == null) {
                return;
            }
            confirm(NewYearI18n.SLEIGH_CANCEL_CONFIRM, confirmed -> {
                if (confirmed && !manager.isPending()) {
                    manager.cancelOrder(UUID.fromString(id));
                }
            });
        }

        private void update(SleighPayload.OrderView order) {
            String id = order.getId().toString();
            boolean changed = !id.equals(shown);
            if (changed) {
                shown = id;
                boolean named = order.getKind() == SleighOrderKind.NAMED;
                title.setTitle(kindName(order));
                gift.show(order.getGiftModel(), order.getGiftName(), order.getRarity(),
                        NewYearI18n.SLEIGH_GIFT_CAPTION);
                toy.root.setEnabled(named);
                if (named) {
                    toy.show(order.getToyModel(), order.getToyName(), order.getToyRarity(),
                            NewYearI18n.SLEIGH_TOY_CAPTION);
                }
            }

            // Before the gift is made a wish only says what to aim for; then it shows whether the gift meets it.
            List<Wish> list = wishes(order);
            wishesTitle.setEnabled(!list.isEmpty());
            for (int i = 0; i < wishLines.size(); i++) {
                wishLines.get(i).update(i < list.size() ? list.get(i) : null, order.isReady());
            }
            showLine(flightInfo, !order.isReady() ? null
                    : !canFlyOrders && flightBlocker != null ? flightBlocker
                    : view.getMaximumFlightBonus() <= 0 ? NewYearI18n.SLEIGH_WAY_FLIGHT_PLAIN : flightBonusText());
            if (changed) {
                details.setScrollProgress(0);
            }

            setTextIfChanged(bonusValue, orderBonus(order));
            bonusValue.setColor(Palette.WHITE);

            // Both ways open once the gift is made; until then the hand in says what is missing.
            orderReady = order.isReady() && order.getPayout() != null;
            setTextIfChanged(handIn, orderReady
                    ? SimulatorI18n.of(NewYearI18n.SLEIGH_HAND_IN_FOR, money(order.getPayout()))
                    : NewYearI18n.SLEIGH_CRAFT);
            setActionActive(handIn, canAct && orderReady);
            setActionActive(flight, orderReady && canFlyOrders);
            setActionActive(cancel, canAct);
        }
    }

    private static final class WishLine {

        private static final double BONUS_WIDTH = 96;

        private final CarvedRectangle root = new CarvedRectangle().setCarveSize(4)
                .setColor(NewYearMenuTheme.CARD);
        private final Rectangle resultMarker = new Rectangle().setOriginAndAlign(Relative.LEFT)
                .setPos(new V3(2, 0)).setInteractive(false);
        private final Text value = new Text().setOriginAndAlign(Relative.TOP_RIGHT)
                .setPos(new V3(-INSET, INSET)).setInteractive(false);
        private final Text text = paragraph(ORDER_BODY_WIDTH - 2 * INSET - BONUS_WIDTH - GAP);
        private final Text status = paragraph(ORDER_BODY_WIDTH - 2 * INSET - BONUS_WIDTH - GAP)
                .setColor(SECONDARY);
        private String tooltip = "";

        private WishLine() {
            VerticalLayout condition = new VerticalLayout().setSpacing(LINE_GAP).setPos(new V3(INSET, INSET))
                    .addChild(text, status);
            root.addChild(condition, value, resultMarker);
            NewYearTooltips.text(root, () -> tooltip);
        }

        private void update(Wish wish, boolean ready) {
            root.setEnabled(wish != null);
            if (wish == null) {
                return;
            }
            setTextIfChanged(text, wish.text);
            setTextIfChanged(value, SimulatorI18n.of(NewYearI18n.SLEIGH_PERCENT, percent(wish.bonus)));
            setTextIfChanged(status, !ready ? NewYearI18n.SLEIGH_WISH_STATUS_PENDING
                    : wish.met ? NewYearI18n.SLEIGH_WISH_STATUS_MET : NewYearI18n.SLEIGH_WISH_STATUS_MISSED);
            double contentHeight = Math.max(LINE, text.getSizeY()) + LINE_GAP + Math.max(LINE, status.getSizeY());
            double height = Math.ceil((2 * INSET + contentHeight) / 2) * 2;
            if (root.getSizeY() != height) {
                root.setSize(new V3(ORDER_BODY_WIDTH, height));
                resultMarker.setSize(new V3(2, height - 2 * LINE_GAP));
            }
            boolean missed = ready && !wish.met;
            text.setColor(Palette.WHITE);
            resultMarker.setColor(wish.met ? Palette.GREEN_LIGHT : Palette.RED).setEnabled(ready);
            value.setColor(missed ? TEXT_MUTED : Palette.GREEN_LIGHT);
            tooltip = !ready ? NewYearI18n.SLEIGH_WISH_PENDING
                    : wish.met ? NewYearI18n.SLEIGH_WISH_MET : NewYearI18n.SLEIGH_WISH_MISSED;
        }
    }

    private static final class Wish {

        private final String text;
        private final boolean met;
        private final double bonus;

        private Wish(String text, boolean met, double bonus) {
            this.text = text;
            this.met = met;
            this.bonus = bonus;
        }
    }

    private static List<Wish> wishes(SleighPayload.OrderView order) {
        List<Wish> wishes = new ArrayList<>();
        if (order.getMinToyRarity() != null) {
            wishes.add(new Wish(SimulatorI18n.of(NewYearI18n.SLEIGH_WISH_TOY_RARITY,
                    order.getMinToyRarity().getColoredDisplayName()),
                    order.isToyRarityMet(), order.getStarBonus()));
        }
        if (order.getMinCondition() != null) {
            ToyCondition condition = order.getMinCondition();
            wishes.add(new Wish(SimulatorI18n.of(NewYearI18n.SLEIGH_WISH_CONDITION,
                    SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, condition.getColor(), condition.getDisplayName())),
                    order.isConditionMet(), order.getStarBonus()));
        }
        if (order.getMinWeight() > 0) {
            wishes.add(new Wish(SimulatorI18n.of(NewYearI18n.SLEIGH_WISH_WEIGHT,
                    String.format(Locale.ROOT, "%.1f", order.getMinWeight())), order.isWeightMet(), order.getStarBonus()));
        }
        return wishes;
    }

    /** The free slot: when the next order comes and what orders ask for. */
    private static final class FreeDetails {

        private final Container root = new Container().setSize(new V3(RIGHT_INNER, INNER_HEIGHT));
        private final Text countdown = paragraph(RIGHT_INNER);
        private final Text info = paragraph(RIGHT_INNER).setColor(SECONDARY);

        private FreeDetails() {
            root.addChild(new VerticalLayout()
                    .setSpacing(GAP)
                    .addChild(getTitleElement(NewYearI18n.SLEIGH_FREE_SLOT, RIGHT_INNER), countdown, info));
        }

        private void update() {
            setTextIfChanged(info, NewYearI18n.SLEIGH_FREE_SLOT_INFO);
        }
    }

    /** The next slot: what buying it gives and the button that buys it. */
    private final class LockedDetails {

        private final Container root = new Container().setSize(new V3(RIGHT_INNER, INNER_HEIGHT));
        private final Text description = paragraph(RIGHT_INNER);
        private final Text info = paragraph(RIGHT_INNER).setColor(SECONDARY);
        private final Button buy;

        private LockedDetails() {
            buy = button("", RIGHT_INNER, NewYearMenuTheme.PRIMARY, this::confirmUpgrade);
            buy.setOriginAndAlign(Relative.BOTTOM_LEFT);
            root.addChild(new VerticalLayout()
                    .setSpacing(GAP)
                    .addChild(getTitleElement(NewYearI18n.SLEIGH_NEW_SLOT, RIGHT_INNER), description, info), buy);
        }

        private void update(SleighPayload.View shown) {
            setTextIfChanged(description, SimulatorI18n.of(NewYearI18n.SLEIGH_SLOTS_AFTER, shown.getNextSlots()));
            setTextIfChanged(info, NewYearI18n.SLEIGH_SLOTS_TOOLTIP);
            setTextIfChanged(buy, SimulatorI18n.of(NewYearI18n.SLEIGH_UPGRADE_FOR, money(shown.getSlotUpgradeCost())));
            setActionActive(buy, canAct && shown.isSlotUpgradeAffordable());
        }

        private void confirmUpgrade() {
            SleighPayload.View shown = view;
            if (shown == null || shown.getNextSlots() <= 0 || shown.getSlotUpgradeCost() == null) {
                return;
            }
            confirm(SimulatorI18n.of(NewYearI18n.SLEIGH_SLOTS_CONFIRM, shown.getNextSlots(),
                    money(shown.getSlotUpgradeCost())), confirmed -> {
                if (confirmed && !manager.isPending()) {
                    manager.upgrade(SleighUpgradeType.SLOTS);
                }
            });
        }
    }
}
