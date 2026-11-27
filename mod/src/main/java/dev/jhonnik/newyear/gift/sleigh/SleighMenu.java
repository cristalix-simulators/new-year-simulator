package dev.jhonnik.newyear.gift.sleigh;

import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.amount.AmountInput;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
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
    private static final double COLUMN_WIDTH = 450;
    private static final double CONTENT_WIDTH = COLUMN_WIDTH - INSET * 2;
    private static final double CONTENT_HEIGHT = 304;

    private static final double ORDER_WIDTH = CONTENT_WIDTH - 14;
    private static final double ORDER_HEIGHT = 74;
    private static final double ORDERS_HEIGHT = CONTENT_HEIGHT - 28;
    private static final double CANCEL_SIZE = 34;
    private static final double ACTION_GAP = 10;

    private final SleighManager manager;

    private final ProgressBar fuel = new ProgressBar()
            .setSize(new V3(CONTENT_WIDTH, 26))
            .setCarveSize(2)
            .setInset(2);
    private final Text wood = muted(CONTENT_WIDTH);
    private final Text hint = muted(CONTENT_WIDTH);
    private final Text nextOrder = muted(CONTENT_WIDTH);
    private final Text status = muted(COLUMN_WIDTH * 2 + INSET);

    private final VerticalScrollView<VerticalLayout> orders = new VerticalScrollView<>(VerticalLayout.class);
    private final List<OrderRow> orderRows = new ArrayList<>();
    private boolean ordersInitialized;

    private final AmountInput refuelAmount = new AmountInput();
    private final Button refuel;
    private boolean canRefuel;
    private final Button normal;
    private final Button contracted;

    public SleighMenu(SleighManager manager) {
        this.manager = manager;

        fuel.setColor(SURFACE_RAISED);
        fuel.getBar().setColor(Palette.GREEN).setOutline(0);

        refuelAmount.setSize(new V3(CONTENT_WIDTH, 38));
        refuelAmount.setMax(new BigNumber(100));
        refuel = button(NewYearI18n.SLEIGH_REFUEL, CONTENT_WIDTH, 38, PRIMARY_BUTTON,
                () -> manager.refuel(refuelAmount.getAmount().toInt()));
        refuelAmount.setChangeListener(amount -> updateRefuelButton());
        double departureWidth = (CONTENT_WIDTH - ACTION_GAP) / 2;
        normal = button(NewYearI18n.SLEIGH_GIFT_DELIVERY_BUTTON, departureWidth, 44, PRIMARY_BUTTON, () -> manager.start(false));
        contracted = button(NewYearI18n.SLEIGH_ORDERS_DELIVERY_BUTTON, departureWidth, 44, PRIMARY_BUTTON, () -> manager.start(true));

        orders.setSize(new V3(ORDER_WIDTH, ORDERS_HEIGHT));
        orders.getLayout().setSpacing(8);
        orders.getBar().setColor(SCROLL_BAR);
        orders.getHandle().setColor(SCROLL_HANDLE);

        fuel.setPos(new V3(0, 0));
        wood.setPos(new V3(0, 36));
        refuelAmount.setPos(new V3(0, 60));
        refuel.setPos(new V3(0, 108));
        normal.setPos(new V3(0, 204));
        contracted.setPos(new V3(departureWidth + ACTION_GAP, 204));
        hint.setPos(new V3(0, 258));

        Container preparation = new Container().setSize(new V3(CONTENT_WIDTH, CONTENT_HEIGHT))
                .addChild(fuel, wood, refuelAmount, refuel,
                        getTitleElement(NewYearI18n.SLEIGH_DEPARTURE, CONTENT_WIDTH).setPos(new V3(0, 164)),
                        normal, contracted, hint);
        Container orderList = new Container().setSize(new V3(CONTENT_WIDTH, CONTENT_HEIGHT))
                .addChild(nextOrder, new Wrapper(orders).setPos(new V3(0, 28)));

        getRootElement().addChild(new HorizontalLayout().setSpacing(INSET).addChild(
                block(NewYearI18n.SLEIGH_PREPARATION, preparation),
                block(NewYearI18n.SLEIGH_ORDERS, orderList)), status);

        setHeader(NewYearI18n.SLEIGH_MENU_TITLE);

        UIHintElement fuelHint = new UIHintElement("fuel").follow(refuelAmount)
                .setText(NewYearI18n.SLEIGH_TUTORIAL_FUEL)
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        UIHintElement ordersHint = new UIHintElement("orders").follow(orderList)
                .setText(NewYearI18n.SLEIGH_TUTORIAL_ORDERS)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        UIHintElement deliveryHint = new UIHintElement("delivery").follow(contracted)
                .setText(NewYearI18n.SLEIGH_TUTORIAL_DELIVERY)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        preparation.addChild(fuelHint, deliveryHint);
        orderList.addChild(ordersHint);
        TutorialSequence tutorial = new TutorialSequence("new-year-sleigh", fuelHint, ordersHint, deliveryHint);
        addTutorialSequence(tutorial);
        setInfoSequence(tutorial);
    }

    private static Text muted(double width) {
        return new Text().setColor(TEXT_MUTED).setAutoSkip(width);
    }

    private static BlockElement<Container> block(String title, Container content) {
        BlockElement<Container> block = AbstractMenu.getBlock(title, CONTENT_WIDTH, content);
        block.setInset(INSET).setColor(BACKGROUND_COLOR);
        return block;
    }

    private Button button(String text, double width, double height, ButtonColor color, Runnable action) {
        Button button = new Button()
                .setText(text)
                .setSize(new V3(width, height))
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
        int maxRefuel = view.getMaxRefuelWood();
        canRefuel = available && !view.isUnlimitedFuel() && view.getFuel() < view.getCapacity() && maxRefuel > 0;
        refuelAmount.setEnabled(!view.isUnlimitedFuel());
        refuel.setEnabled(!view.isUnlimitedFuel());
        wood.setEnabled(!view.isUnlimitedFuel());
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
        String amount = fuelAmount + " / " + capacity;
        fuel.setText(SleighFlightHud.FUEL_ICON + (view.isUnlimitedFuel() ? " \u221e" : " " + amount));
        fuel.setTooltip(view.isUnlimitedFuel() ? NewYearI18n.SLEIGH_UNLIMITED_FUEL
                : SimulatorI18n.of(NewYearI18n.SLEIGH_FUEL_CAPACITY,
                        fuelAmount, capacity));

        wood.setValue(SimulatorI18n.of(NewYearI18n.SLEIGH_WOOD_LEVEL, view.getWoodLevel()));

        boolean departureAllowed = view.isNight() || view.isGuideDepartureAllowed();
        hint.setEnabled(!stationAllowed || !departureAllowed);
        hint.setValue(!stationAllowed ? NewYearI18n.SLEIGH_APPROACH_STATION : NewYearI18n.SLEIGH_NIGHT_DEPARTURE);

        setActionActive(normal, canLaunch && departureAllowed && hasFuel);

        boolean ready = false;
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

            if (orderRows.isEmpty()) {
                orders.addChild(emptyOrders());
            }

            ordersInitialized = true;
            orders.setScrollProgress(progress);
        }

        for (int i = 0; i < orderRows.size(); i++) {
            SleighPayload.OrderView order = view.getOrders().get(i);
            ready |= order.isReady();
            orderRows.get(i).update(order, available);
        }

        setActionActive(contracted, canLaunch && view.isNight() && hasFuel && ready);

        nextOrder.setValue(SimulatorI18n.of(NewYearI18n.SLEIGH_NEXT_ORDER, Math.max(0, view.getNextOrderMillis() / 1000)));
        String message = view.getMessage();
        status.setValue(message == null ? "" : message);
        status.setEnabled(message != null && !message.isEmpty());
    }

    void updateCountdown(SleighPayload.View view, long sinceUpdate) {
        long remaining = Math.max(0, view.getNextOrderMillis() - (long) (sinceUpdate * view.getOrderTimerRate()));
        nextOrder.setValue(view.getOrderTimerRate() == 0 ? NewYearI18n.SLEIGH_ORDER_SLOTS_FULL
                : SimulatorI18n.of(NewYearI18n.SLEIGH_NEXT_ORDER, remaining / 1000));
    }

    private Container emptyOrders() {
        return new Container()
                .setSize(new V3(ORDER_WIDTH, ORDERS_HEIGHT - 20))
                .addChild(new VerticalLayout()
                        .setSpacing(8)
                        .setOriginAndAlign(Relative.CENTER)
                        .addChild(
                                new Text(NewYearI18n.SLEIGH_NO_ORDERS).setColor(TEXT_MUTED)
                        ));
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

    /** Карточка заказа: полоска и название цветом редкости, под ним доплата и статус, «Отказ» справа. */
    private final class OrderRow {

        private final UUID id;
        private final CarvedRectangle card;
        private final Rectangle rarityStripe = new Rectangle()
                .setSize(new V3(4, ORDER_HEIGHT - 16))
                .setPos(new V3(8, 8))
                .setInteractive(false);
        private final Text name = new Text()
                .setPos(new V3(22, 12))
                .setClientAutoSkip(ORDER_WIDTH - 22 - CANCEL_SIZE - 24);
        private final Text details = new Text()
                .setColor(TEXT_MUTED);
        private final Text state = new Text();
        private final HorizontalLayout info = new HorizontalLayout()
                .setSpacing(24)
                .setPos(new V3(22, 42))
                .addChild(details, state);
        private final Button cancel;

        private OrderRow(SleighPayload.OrderView order) {
            id = order.getId();

            cancel = new Button()
                    .setText("")
                    .setSize(new V3(CANCEL_SIZE, CANCEL_SIZE))
                    .setButtonColor(REMOVE_BUTTON)
                    .setOriginAndAlign(Relative.RIGHT)
                    .setPos(new V3(-10, 0));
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
                    .addChild(rarityStripe, name, info, cancel);
        }

        private void update(SleighPayload.OrderView order, boolean available) {
            Color rarity = HasRarityElement.fromRarity(order.getRarity());
            Color nameColor = rarity == null ? Palette.WHITE : rarity;

            rarityStripe.setColor(nameColor);
            name.setValue(order.getGiftName());
            name.setColor(nameColor);
            details.setValue(SimulatorI18n.of(NewYearI18n.SLEIGH_ORDER_BONUS, Math.round(order.getBonus() * 100)));
            state.setValue(order.isReady() ? NewYearI18n.SLEIGH_READY : NewYearI18n.SLEIGH_CRAFT);
            state.setColor(order.isReady() ? Palette.GREEN_LIGHT : Palette.YELLOW_LIGHT);

            setActionActive(cancel, available);
        }
    }
}
