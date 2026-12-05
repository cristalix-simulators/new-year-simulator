package dev.jhonnik.newyear.gift.sleigh;

import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.amount.AmountInput;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class SleighMenu extends AbstractMenu {

    private static final double INSET = 14;
    private static final double GAP = 10;
    private static final double BUTTON_GAP = 8;
    private static final double CONTENT_WIDTH = 760;
    private static final double BUTTON_HEIGHT = 38;
    private static final double FUEL_BAR_HEIGHT = 28;
    private static final double REFUEL_BUTTON_WIDTH = 264;
    private static final double DEPARTURE_WIDTH = (CONTENT_WIDTH - BUTTON_GAP) / 2;

    private static final double ORDER_WIDTH = CONTENT_WIDTH - 14;
    private static final double ORDER_HEIGHT = 54;
    private static final double VISIBLE_ORDERS = 3;
    private static final double ORDERS_HEIGHT = VISIBLE_ORDERS * ORDER_HEIGHT + (VISIBLE_ORDERS - 1) * BUTTON_GAP;
    private static final double BONUS_RIGHT = INSET + BUTTON_HEIGHT + INSET;

    private final SleighManager manager;

    private final ProgressBar fuel = new ProgressBar()
            .setSize(new V3(CONTENT_WIDTH, FUEL_BAR_HEIGHT))
            .setCarveSize(2)
            .setInset(2);
    private final Text wood = line();
    private final Text hint = line();
    private final Text status = line();
    private final Text nextOrder = new Text()
            .setColor(TEXT_HOVER)
            .setOriginAndAlign(Relative.CENTER);
    private final CarvedRectangle nextOrderRow = new CarvedRectangle()
            .setSize(new V3(ORDER_WIDTH, ORDER_HEIGHT))
            .setCarveSize(2)
            .setColor(SURFACE_DIM)
            .addChild(nextOrder);

    private final VerticalScrollView<VerticalLayout> orders = new VerticalScrollView<>(VerticalLayout.class);
    private final List<OrderRow> orderRows = new ArrayList<>();
    private boolean ordersInitialized;

    private final AmountInput refuelAmount = new AmountInput();
    private final Button refuel;
    private final UIHintElement refuelHint;
    private boolean canRefuel;
    private boolean ordersHighlighted;
    private final Button normal;
    private final Button contracted;

    public SleighMenu(SleighManager manager) {
        this.manager = manager;

        fuel.setColor(SURFACE_RAISED);
        fuel.getBar().setColor(Palette.GREEN).setOutline(0);

        refuelAmount.setSize(new V3(CONTENT_WIDTH - REFUEL_BUTTON_WIDTH - BUTTON_GAP, BUTTON_HEIGHT));
        refuelAmount.setMax(new BigNumber(100));
        refuel = button(NewYearI18n.SLEIGH_REFUEL, REFUEL_BUTTON_WIDTH, PRIMARY_BUTTON,
                () -> manager.refuel(refuelAmount.getAmount().toInt()));
        refuelAmount.setChangeListener(amount -> updateRefuelButton());
        HorizontalLayout refuelRow = new HorizontalLayout()
                .setSpacing(BUTTON_GAP)
                .addChild(refuelAmount, refuel);

        normal = button(NewYearI18n.SLEIGH_GIFT_DELIVERY_BUTTON, DEPARTURE_WIDTH, PRIMARY_BUTTON, () -> manager.start(false));
        contracted = button(NewYearI18n.SLEIGH_ORDERS_DELIVERY_BUTTON, DEPARTURE_WIDTH, PRIMARY_BUTTON, () -> manager.start(true));
        HorizontalLayout departures = new HorizontalLayout()
                .setSpacing(BUTTON_GAP)
                .addChild(normal, contracted);

        orders.setSize(new V3(ORDER_WIDTH, ORDERS_HEIGHT));
        orders.getLayout().setSpacing(BUTTON_GAP);
        orders.getBar().setColor(SCROLL_BAR);
        orders.getHandle().setColor(SCROLL_HANDLE);
        Wrapper orderList = new Wrapper(orders);

        refuelHint = new UIHintElement("fuel", refuelRow)
                .setText(NewYearI18n.SLEIGH_TUTORIAL_FUEL)
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        UIHintElement ordersHint = new UIHintElement("orders", orderList)
                .setText(NewYearI18n.SLEIGH_TUTORIAL_ORDERS)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        UIHintElement deliveryHint = new UIHintElement("delivery", departures)
                .setText(NewYearI18n.SLEIGH_TUTORIAL_DELIVERY)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);

        VerticalLayout panel = new VerticalLayout()
                .setInset(INSET)
                .setSpacing(GAP)
                .setCarveSize(4)
                .setColor(BACKGROUND_COLOR)
                .addChild(
                        getTitleElement(NewYearI18n.SLEIGH_FUEL, CONTENT_WIDTH), fuel, refuelHint, wood,
                        getTitleElement(NewYearI18n.SLEIGH_ORDERS, CONTENT_WIDTH), ordersHint,
                        getTitleElement(NewYearI18n.SLEIGH_DEPARTURE, CONTENT_WIDTH), deliveryHint, hint, status);

        getRootElement().addChild(panel);

        setHeader(NewYearI18n.SLEIGH_MENU_TITLE);

        TutorialSequence tutorial = new TutorialSequence("new-year-sleigh", refuelHint, ordersHint, deliveryHint);
        addTutorialSequence(tutorial);
        setInfoSequence(tutorial);
    }

    private static Text line() {
        return new Text()
                .setColor(TEXT_HOVER)
                .setAutoSkip(CONTENT_WIDTH)
                .setOriginAndAlign(Relative.CENTER)
                .setEnabled(false);
    }

    private Button button(String text, double width, ButtonColor color, Runnable action) {
        Button button = new Button()
                .setText(text)
                .setSize(new V3(width, BUTTON_HEIGHT))
                .setButtonColor(color);

        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (manager.isPending()) {
                return;
            }
            action.run();
        });

        return button;
    }

    public void render(SleighPayload.View view) {
        boolean available = !view.isFlying();
        boolean stationAllowed = !view.isRequireNearStation() || view.isNearStation();
        boolean canLaunch = available && stationAllowed;
        boolean hasFuel = view.isUnlimitedFuel() || view.getFuel() > 0;
        boolean departureAllowed = view.isNight() || view.isGuideDepartureAllowed();

        renderFuel(view, available);
        renderOrders(view, available);

        long ready = view.getOrders().stream().filter(SleighPayload.OrderView::isReady).count();
        boolean canDeliver = canLaunch && departureAllowed && hasFuel;
        boolean canDeliverOrders = canLaunch && view.isNight() && hasFuel && ready > 0;

        setActionActive(normal, canDeliver);
        setActionActive(contracted, canDeliverOrders);
        contracted.setText(ready > 0
                ? SimulatorI18n.of(NewYearI18n.SLEIGH_ORDERS_DELIVERY_READY_BUTTON, ready)
                : NewYearI18n.SLEIGH_ORDERS_DELIVERY_BUTTON);
        // Ready orders pay extra, so their delivery is the one to take. The color is set only when
        // that changes, the menu theme owns it in between.
        if (ordersHighlighted != ready > 0) {
            ordersHighlighted = ready > 0;
            contracted.setButtonColor(ordersHighlighted ? SUCCESS_BUTTON : PRIMARY_BUTTON);
        }

        String blocker = !stationAllowed ? NewYearI18n.SLEIGH_APPROACH_STATION
                : !departureAllowed || !view.isNight() && ready > 0 ? NewYearI18n.SLEIGH_NIGHT_DEPARTURE
                : !hasFuel ? NewYearI18n.SLEIGH_INSUFFICIENT_DEPARTURE_FUEL
                : ready == 0 ? NewYearI18n.SLEIGH_CRAFT_ORDER_GIFT
                : null;
        showLine(hint, canDeliver && canDeliverOrders ? null : blocker);

        updateCountdown(view, 0);
        showLine(status, view.getMessage());
    }

    private void renderFuel(SleighPayload.View view, boolean available) {
        int maxRefuel = view.getMaxRefuelWood();
        canRefuel = available && !view.isUnlimitedFuel() && view.getFuel() < view.getCapacity() && maxRefuel > 0;
        refuelHint.setEnabled(!view.isUnlimitedFuel());
        refuelAmount.setMax(new BigNumber(maxRefuel));
        int selected = refuelAmount.getAmount().toInt();
        int clamped = Math.min(maxRefuel, Math.max(1, selected));
        if (clamped != selected) {
            refuelAmount.setAmount(new BigNumber(clamped));
        }
        updateRefuelButton();

        double fraction = view.isUnlimitedFuel() ? 1 : view.getCapacity() <= 0 ? 0
                : Math.max(0, Math.min(1, view.getFuel() / view.getCapacity()));
        fuel.setProgressInstant(fraction);
        fuel.getBar().setColor(view.isUnlimitedFuel() ? Palette.PURPLE_LIGHT : fraction < 0.2 ? Palette.YELLOW : Palette.GREEN);
        String fuelAmount = String.format(Locale.ROOT, fraction >= 1 ? "%.0f" : "%.1f", view.getFuel());
        String capacity = String.format(Locale.ROOT, "%.0f", view.getCapacity());
        fuel.setText(SleighFlightHud.FUEL_ICON + (view.isUnlimitedFuel() ? " ∞" : " " + fuelAmount + " / " + capacity));
        fuel.setTooltip(view.isUnlimitedFuel() ? NewYearI18n.SLEIGH_UNLIMITED_FUEL
                : SimulatorI18n.of(NewYearI18n.SLEIGH_FUEL_CAPACITY, fuelAmount, capacity));

        showLine(wood, view.isUnlimitedFuel() ? null
                : SimulatorI18n.of(NewYearI18n.SLEIGH_WOOD_LEVEL, view.getWoodLevel()));
    }

    private void renderOrders(SleighPayload.View view, boolean available) {
        boolean sameOrders = ordersInitialized && orderRows.size() == view.getOrders().size();

        if (sameOrders) {
            for (int i = 0; i < orderRows.size(); i++) {
                if (!Objects.equals(orderRows.get(i).id, view.getOrders().get(i).getId())) {
                    sameOrders = false;
                    break;
                }
            }
        }

        if (!sameOrders) {
            double progress = orders.getScrollProgress();
            orders.clearChildren();
            orderRows.clear();

            for (SleighPayload.OrderView order : view.getOrders()) {
                OrderRow row = new OrderRow(order);
                orderRows.add(row);
                orders.addChild(row.card);
            }

            orders.addChild(nextOrderRow);

            ordersInitialized = true;
            orders.setScrollProgress(progress);
        }

        for (int i = 0; i < orderRows.size(); i++) {
            orderRows.get(i).update(view.getOrders().get(i), available);
        }
    }

    /** The row after the orders counts down to the next one while there is a free slot for it. */
    void updateCountdown(SleighPayload.View view, long sinceUpdate) {
        boolean waiting = view.getOrderTimerRate() != 0;
        long remaining = Math.max(0, view.getNextOrderMillis() - (long) (sinceUpdate * view.getOrderTimerRate()));
        nextOrderRow.setEnabled(waiting || view.getOrders().isEmpty());
        nextOrder.setValue(waiting
                ? SimulatorI18n.of(NewYearI18n.SLEIGH_NEXT_ORDER, remaining / 1000)
                : NewYearI18n.SLEIGH_NO_ORDERS);
    }

    private static void showLine(Text line, String value) {
        boolean present = value != null && !value.isEmpty();
        line.setValue(present ? value : "");
        line.setEnabled(present);
    }

    private void updateRefuelButton() {
        setActionActive(refuel, canRefuel && refuelAmount.getAmount().greaterThan(BigNumber.ZERO));
    }

    private void setActionActive(Button button, boolean available) {
        if (button.isActive() != available) {
            button.setActiveInstant(available);
        }
        button.setInteractive(available);
    }

    /** Order row: rarity stripe, gift name and state on the left, bonus and cancel button on the right. */
    private final class OrderRow {

        private final UUID id;
        private final CarvedRectangle card;
        private final Rectangle rarityStripe = new Rectangle()
                .setSize(new V3(4, ORDER_HEIGHT - 16))
                .setPos(new V3(8, 8))
                .setInteractive(false);
        private final Text name = new Text()
                .setPos(new V3(22, 8))
                .setClientAutoSkip((ORDER_WIDTH - 220) / 2);
        private final Text state = new Text()
                .setPos(new V3(22, 30));
        private final Text bonus = new Text()
                .setColor(Palette.GREEN_LIGHT)
                .setOriginAndAlign(Relative.RIGHT)
                .setPos(new V3(-BONUS_RIGHT, 0));
        private final Button cancel;

        private OrderRow(SleighPayload.OrderView order) {
            id = order.getId();

            cancel = new Button()
                    .setText("")
                    .setSize(new V3(BUTTON_HEIGHT, BUTTON_HEIGHT))
                    .setButtonColor(REMOVE_BUTTON)
                    .setOriginAndAlign(Relative.RIGHT)
                    .setPos(new V3(-8, 0));
            NewYearTooltips.text(cancel, NewYearI18n.SLEIGH_CANCEL);

            cancel.registerEvent(ButtonLeftActionEvent.class, event -> {
                if (manager.isPending()) {
                    return;
                }
                manager.cancelOrder(id);
            });

            card = new CarvedRectangle()
                    .setSize(new V3(ORDER_WIDTH, ORDER_HEIGHT))
                    .setCarveSize(2)
                    .setColor(SURFACE_RAISED)
                    .addChild(rarityStripe, name, state, bonus, cancel);
        }

        private void update(SleighPayload.OrderView order, boolean available) {
            Color rarity = HasRarityElement.fromRarity(order.getRarity());
            Color nameColor = rarity == null ? Palette.WHITE : rarity;

            rarityStripe.setColor(nameColor);
            name.setValue(order.getGiftName());
            name.setColor(nameColor);
            bonus.setValue(SimulatorI18n.of(NewYearI18n.SLEIGH_ORDER_BONUS, Math.round(order.getBonus() * 100)));
            state.setValue(order.isReady() ? NewYearI18n.SLEIGH_READY : NewYearI18n.SLEIGH_CRAFT);
            state.setColor(order.isReady() ? Palette.GREEN_LIGHT : Palette.YELLOW_LIGHT);

            setActionActive(cancel, available);
        }
    }
}
