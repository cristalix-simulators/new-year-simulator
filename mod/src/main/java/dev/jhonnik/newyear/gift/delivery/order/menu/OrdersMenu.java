package dev.jhonnik.newyear.gift.delivery.order.menu;

import gg.cristalix.enginex.util.TextUtil;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.visual.display.Display;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class OrdersMenu extends AbstractMenu {

    private static final double WIDTH = 708;
    private static final double HEIGHT = 404;

    private static final double INSET = 14;
    private static final double CONTENT_TOP = 74;

    private static final double CARD_WIDTH = 680;

    private static final Color URGENT_BORDER = Palette.YELLOW;
    private static final Color URGENT_ACCENT = Palette.YELLOW_LIGHT;

    private static final Color EXPIRED = Palette.RED_LIGHT;

    private static final ResourceLocation GENERIC_GIFT =
            SimulatorTexture.register(
                    "simulator:textures/menu/menu_gift.png"
            );

    private final Container currentPane =
            new Container().setSize(new V3(WIDTH, HEIGHT));

    private final CarvedRectangle panel = new CarvedRectangle()
            .setSize(new V3(WIDTH, HEIGHT))
            .setCarveSize(3)
            .setColor(NewYearMenuTheme.PANEL)
            .setOutlineColor(NewYearMenuTheme.BORDER);

    private final ActiveCard urgentCard = new ActiveCard(true);
    private final ActiveCard normalCard = new ActiveCard(false);

    private final CarvedRectangle stateCard = new CarvedRectangle()
            .setSize(new V3(CARD_WIDTH, 112))
            .setPos(new V3(INSET, CONTENT_TOP))
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.CARD)
            .setOutlineColor(NewYearMenuTheme.BORDER);

    private final Text stateTitle = label("", 94, 24, 1.02)
            .setFont(Font.MINECRAFT_FIVE)
            .setColor(NewYearMenuTheme.TITLE);

    private final Text stateDescription = label("", 94, 58, 0.72)
            .setColor(NewYearMenuTheme.MUTED)
            .setClientAutoSkip(520 / 0.72);

    private double activeHeight = HEIGHT;

    public OrdersMenu() {
        stateCard.addChild(
                SimulatorTexture.image(GENERIC_GIFT)
                        .setSize(new V3(56, 56))
                        .setPos(new V3(18, 28))
                        .setInteractive(false),
                stateTitle,
                stateDescription
        );

        currentPane.addChild(
                urgentCard,
                normalCard,
                stateCard
        );

        panel.addChild(currentPane);

        getRootElement().addChild(panel);

        setHeader(NewYearI18n.GIFT_ORDERS_MENU_GIFT_DELIVERY);

        showState(
                NewYearI18n.GIFT_ORDERS_MENU_LOADING_ORDERS,
                NewYearI18n.GIFT_ORDERS_MENU_LOADING_ORDERS_HINT
        );

        TutorialSequence info = new TutorialSequence("new-year-orders");
        addTutorialSequence(info);
        setInfoSequence(info);
    }

    public void prepareOpen() {

        urgentCard.update(null);
        normalCard.update(null);

        showState(
                NewYearI18n.GIFT_ORDERS_MENU_LOADING_ORDERS,
                NewYearI18n.GIFT_ORDERS_MENU_LOADING_ORDERS_HINT
        );

    }

    public void setPayload(OrdersMenuPayload payload) {
        if (payload == null) {
            return;
        }

        if (payload.getError() != null) {
            showState(NewYearI18n.GIFT_ORDERS_MENU_ORDERS_LOAD_FAILED, plain(payload.getError()));
        } else {
            updateActive(payload);
        }
    }

    public void tick() {
        urgentCard.tick();
    }

    private void updatePanelHeight() {
        panel.setSize(new V3(
                WIDTH,
                activeHeight
        ));
    }

    private void updateActive(OrdersMenuPayload payload) {
        DeliveryOrderView normal = null;
        DeliveryOrderView urgent = null;

        if (payload.getActive() != null) {
            for (DeliveryOrderView view : payload.getActive()) {
                if (view == null) {
                    continue;
                }

                if (view.getKind() == DeliveryOrderView.Kind.URGENT) {
                    urgent = view;
                } else if (view.getKind()
                        == DeliveryOrderView.Kind.NORMAL) {
                    normal = view;
                }
            }
        }

        urgentCard.update(urgent);
        normalCard.update(normal);

        if (!payload.isNight()) {
            showState(
                    NewYearI18n.GIFT_ORDERS_MENU_DELIVERIES_AT_NIGHT,
                    NewYearI18n.GIFT_ORDERS_MENU_COME_BACK_AT_NIGHT
            );
            return;
        }

        if (urgent == null && normal == null) {
            showState(
                    NewYearI18n.GIFT_ORDERS_MENU_NO_ORDERS,
                    NewYearI18n.GIFT_ORDERS_MENU_NO_ORDERS_HINT
            );
            return;
        }

        stateCard.setEnabled(false);
        urgentCard.setEnabled(true);
        normalCard.setEnabled(true);

        urgentCard.setPos(new V3(INSET, CONTENT_TOP));

        double normalY =
                CONTENT_TOP + urgentCard.getSizeY() + 12;

        normalCard.setPos(new V3(INSET, normalY));

        activeHeight =
                normalY + normalCard.getSizeY() + INSET;

        currentPane.setSize(new V3(WIDTH, activeHeight));
        updatePanelHeight();

        tick();
    }

    private void showState(String title, String description) {
        urgentCard.setEnabled(false);
        normalCard.setEnabled(false);
        stateCard.setEnabled(true);

        fit(stateTitle, "", title, 560);
        stateDescription.setValue(plain(description));

        activeHeight =
                CONTENT_TOP + stateCard.getSizeY() + INSET;

        currentPane.setSize(new V3(WIDTH, activeHeight));
        updatePanelHeight();
    }

    private static Button button(
            String text,
            double x,
            double y,
            double width
    ) {
        return new Button(text)
                .setSize(new V3(width, 34))
                .setPos(new V3(x, y))
                .setButtonColor(NewYearMenuTheme.NEUTRAL);
    }

    private static Text label(
            String value,
            double x,
            double y,
            double scale
    ) {
        return new Text(value)
                .setPos(new V3(x, y))
                .setScale(scale);
    }

    private static Text rightText(
            double inset,
            double y,
            double scale
    ) {
        return new Text()
                .setOriginAndAlign(Relative.TOP_RIGHT)
                .setPos(new V3(-inset, y))
                .setScale(scale);
    }

    private static String plain(String value) {
        if (value == null) {
            return "";
        }

        return TextUtil.getLocalizedText(value)
                .replaceAll("(?i)§[0-9a-fk-or]", "")
                .replaceAll("(?i)¨[0-9a-f]{6}", "")
                .replaceAll("[\\r\\n]+", " ")
                .trim();
    }

    private static void fit(
            Text element,
            String color,
            String value,
            double width
    ) {
        element.setAutoSkip(-1);
        element.setClientAutoSkip(-1);

        String original = plain(value);
        element.setValue(color + original);

        if (element.getScaledSizeX() <= width) {
            return;
        }

        String shortened = original;

        while (!shortened.isEmpty()) {
            int end = shortened.offsetByCodePoints(
                    shortened.length(),
                    -1
            );

            shortened = shortened.substring(0, end);
            element.setValue(color + shortened + "...");

            if (element.getScaledSizeX() <= width) {
                return;
            }
        }

        element.setValue("");
    }

    private static String time(long seconds) {
        return String.format(
                Locale.ROOT,
                "%02d:%02d",
                seconds / 60,
                seconds % 60
        );
    }

    private static List<String> requirementLines(DeliveryOrderView view) {
        List<String> lines = new ArrayList<>();
        if (view.getGiftRarity() != null) {
            lines.add(TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.GIFT_ORDERS_MENU_RARITY,
                    SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME,
                            view.getGiftRarity().getTextColor(), view.getGiftRarity().getDisplayName()))));
        }
        if (view.getGiftLevel() > 0) {
            lines.add(TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.GIFT_ORDERS_MENU_LEVEL, view.getGiftLevel())));
        }
        return lines;
    }

    private static String giftName(DeliveryOrderView view) {
        String name = plain(view.getGiftDisplayName());
        return name.isEmpty() ? NewYearI18n.GIFT_GIFT_THROW_HUD_GIFT : name;
    }

    private static final class ActiveCard extends CarvedRectangle {

        private final boolean urgent;

        private final Text heading =
                label("", 16, 12, 0.82)
                        .setFont(Font.MINECRAFT_FIVE);

        private final Text timer =
                rightText(16, 12, 0.78);

        private final Container iconBox =
                new Container()
                        .setSize(new V3(56, 56))
                        .setPos(new V3(16, 46));

        private final Image genericIcon =
                SimulatorTexture.image(GENERIC_GIFT)
                        .setSize(new V3(56, 56))
                        .setOriginAndAlign(Relative.CENTER)
                        .setInteractive(false);

        private final Text gift =
                label("", 88, 46, 0.98)
                        .setFont(Font.MINECRAFT_FIVE);

        private final Text distance =
                label("", 88, 82, 0.7)
                        .setColor(NewYearMenuTheme.MUTED);

        private final Text requirements = label("", 88, 70, 0.64).setLineHeight(16);

        private final Text payment =
                rightText(16, 54, 0.78);

        private final Text waiting =
                label("", 16, 36, 0.7)
                        .setColor(NewYearMenuTheme.MUTED);

        private final Rectangle progressTrack =
                new Rectangle()
                        .setPos(new V3(16, 124))
                        .setSize(new V3(CARD_WIDTH - 32, 2))
                        .setColor(Palette.GRAY_DARK)
                        .setInteractive(false);

        private final Rectangle progress =
                new Rectangle()
                        .setPos(new V3(16, 124))
                        .setSize(new V3(CARD_WIDTH - 32, 2))
                        .setColor(URGENT_ACCENT)
                        .setInteractive(false);

        private DeliveryOrderView view;
        private long expiresAtNanos;

        private CompoundDisplay display;
        private Display appliedDisplay;
        private UUID displayedOrderId;

        private ActiveCard(boolean urgent) {
            this.urgent = urgent;

            setCarveSize(2);
            setColor(NewYearMenuTheme.CARD);
            setOutlineColor(urgent ? URGENT_BORDER : NewYearMenuTheme.BORDER);

            heading.setValue(
                    urgent ? NewYearI18n.GIFT_ORDERS_MENU_URGENT_DELIVERY : NewYearI18n.GIFT_ORDERS_MENU_REGULAR_DELIVERY
            );

            heading.setColor(
                    urgent ? URGENT_ACCENT : NewYearMenuTheme.TITLE
            );

            iconBox.addChild(genericIcon);

            addChild(
                    heading,
                    timer,
                    iconBox,
                    gift,
                    requirements,
                    distance,
                    payment,
                    waiting,
                    progressTrack,
                    progress
            );

            NewYearTooltips.text(
                    gift,
                    this::giftTooltip,
                    NewYearTooltips.Style.CHRISTMAS_3
            );

            NewYearTooltips.text(
                    iconBox,
                    this::giftTooltip,
                    NewYearTooltips.Style.CHRISTMAS_3
            );

            NewYearTooltips.text(
                    distance,
                    this::destinationTooltip,
                    NewYearTooltips.Style.CHRISTMAS_3
            );

            NewYearTooltips.text(
                    payment,
                    urgent
                            ? NewYearI18n.GIFT_ORDERS_MENU_URGENT_BONUS_HINT
                            : NewYearI18n.GIFT_ORDERS_MENU_REWARD_HINT,
                    NewYearTooltips.Style.CHRISTMAS_3
            );

            update(null);
        }

        private void update(DeliveryOrderView updated) {
            view = updated;

            boolean available = view != null;

            setSize(new V3(
                    CARD_WIDTH,
                    available ? (urgent ? 166 : 120) : 64
            ));

            setOutlineColor(
                    urgent ? URGENT_BORDER : NewYearMenuTheme.BORDER
            );

            iconBox.setEnabled(available);
            gift.setEnabled(available);
            requirements.setEnabled(available && urgent);
            distance.setEnabled(available);
            payment.setEnabled(available);

            timer.setEnabled(available && urgent);
            progressTrack.setEnabled(available && urgent);
            progress.setEnabled(available && urgent);

            waiting.setEnabled(!available);

            if (!available) {
                expiresAtNanos = 0;

                timer.setValue("");
                payment.setValue("");

                waiting.setValue(
                        urgent
                                ? NewYearI18n.GIFT_ORDERS_MENU_WAITING_URGENT
                                : NewYearI18n.GIFT_ORDERS_MENU_WAITING_ADDRESS
                );

                updateDisplay(null);
                return;
            }

            expiresAtNanos = System.nanoTime() + Math.max(0L, view.getRemainingMillis()) * 1_000_000L;

            updateDisplay(view);

            String color = urgent && view.getGiftRarity() != null
                    ? view.getGiftRarity().getTextColor()
                    : "§f";

            fit(
                    gift,
                    color,
                    urgent ? giftName(view) : NewYearI18n.GIFT_ORDERS_MENU_ANY_GIFT,
                    CARD_WIDTH - 88 - 220
            );

            requirements.setValue(String.join("\n", requirementLines(view)));
            distance.setPos(new V3(88, urgent ? 132 : 82));
            progressTrack.setPos(new V3(16, 154));
            progress.setPos(new V3(16, 154));

            distance.setValue(
                    view.getDistance() < 0
                            ? NewYearI18n.GIFT_ORDERS_MENU_OTHER_LOCATION
                            : SimulatorI18n.of(NewYearI18n.GIFT_ORDERS_MENU_DISTANCE, Math.round(view.getDistance()))
            );

            if (!urgent) {
                payment.setValue(NewYearI18n.GIFT_ORDERS_MENU_BY_GIFT_PRICE);
            }

            tick();
        }

        private void updateDisplay(DeliveryOrderView updated) {
            Display nextDisplay =
                    urgent && updated != null
                            ? updated.getGiftDisplay()
                            : null;

            UUID nextOrderId =
                    updated == null ? null : updated.getId();

            boolean specific = nextDisplay != null;

            genericIcon.setEnabled(!specific);

            if (!specific) {
                if (display != null) {
                    iconBox.removeChild(display);
                    display = null;
                }

                appliedDisplay = null;
                displayedOrderId = null;
                return;
            }

            if (display != null
                    && Objects.equals(appliedDisplay, nextDisplay)
                    && Objects.equals(displayedOrderId, nextOrderId)) {
                return;
            }

            if (display != null) {
                iconBox.removeChild(display);
            }

            display = new CompoundDisplay()
                    .setSize(new V3(56, 56))
                    .setOriginAndAlign(Relative.CENTER)
                    .setInteractive(false)
                    .apply(nextDisplay);

            appliedDisplay = nextDisplay;
            displayedOrderId = nextOrderId;

            iconBox.addChild(display);
        }

        private String giftTooltip() {
            if (view == null) {
                return null;
            }

            if (!urgent) {
                return NewYearI18n.GIFT_ORDERS_MENU_ANY_GIFT_TOOLTIP;
            }

            return SimulatorI18n.of(NewYearI18n.GIFT_ORDERS_MENU_REQUIRED_GIFT_TOOLTIP, giftName(view), String.join("\n",requirementLines(view)));
        }

        private String destinationTooltip() {
            if (view == null) {
                return null;
            }

            return SimulatorI18n.of(NewYearI18n.GIFT_ORDERS_MENU_TARGET_TOOLTIP, view.getTargetX(), view.getTargetY(), view.getTargetZ(), (view.getDistance()<0?SimulatorI18n.of(NewYearI18n.GIFT_ORDER_WORLD, plain(view.getWorldId())):""));
        }

        private void tick() {
            if (!urgent || view == null) {
                return;
            }

            long remaining = Math.max(
                    0L,
                    (expiresAtNanos - System.nanoTime()) / 1_000_000L
            );

            long seconds = (remaining + 999L) / 1000L;

            double fraction = view.getDurationMillis() <= 0
                    ? 0
                    : remaining / (double) view.getDurationMillis();

            fraction = Math.max(0, Math.min(1, fraction));

            Color accent = remaining <= 10_000
                    ? EXPIRED
                    : URGENT_ACCENT;

            timer.setColor(accent);
            timer.setValue(
                    remaining == 0
                            ? NewYearI18n.GIFT_ORDERS_MENU_TIME_UP
                            : time(seconds)
            );

            progress.setColor(accent);
            progress.setSize(new V3(
                    (CARD_WIDTH - 32) * fraction,
                    2
            ));

            if (remaining == 0) {
                payment.setValue("");
                setOutlineColor(EXPIRED);
                return;
            }

            double bonus = view.getMinBonus() + (view.getMaxBonus() - view.getMinBonus()) * fraction;

            payment.setValue(
                    SimulatorI18n.of(NewYearI18n.GIFT_ORDERS_MENU_BONUS_PERCENT, Math.round(bonus*100))
            );
        }
    }

}
