package dev.jhonnik.newyear.gift.delivery.order.menu;

import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.visual.display.Display;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public final class OrdersMenu extends AbstractMenu {

    private static final double WIDTH = 708;
    private static final double HEIGHT = 404;

    private static final double INSET = 14;
    private static final double CONTENT_TOP = 74;

    private static final double CARD_WIDTH = 680;
    private static final double HISTORY_WIDTH = 666;
    private static final double HISTORY_HEIGHT = 284;

    private static final Color URGENT_BORDER = Palette.YELLOW;
    private static final Color URGENT_ACCENT = Palette.YELLOW_LIGHT;

    private static final Color EXPIRED = Palette.RED_LIGHT;

    private static final ResourceLocation GENERIC_GIFT =
            SimulatorTexture.register(
                    "simulator:textures/menu/menu_gift.png"
            );

    private final Consumer<String> historyLoader;

    private final Container currentPane =
            new Container().setSize(new V3(WIDTH, HEIGHT));

    private final Container historyPane =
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

    private final Button ordersTab = button(
            "Заказы", 198, 12, 152
    );

    private final Button historyTab = button(
            "История", 358, 12, 152
    );

    private final Button historyButton = button(
            "Обновить", 582, 12, 112
    );

    private final Text historyCount = rightText(18, 77, 0.68)
            .setColor(NewYearMenuTheme.MUTED);

    private final Text historyEmptyText = new Text()
            .setOrigin(Relative.CENTER)
            .setPos(new V3(
                    WIDTH / 2,
                    104 + HISTORY_HEIGHT / 2
            ))
            .setScale(0.8)
            .setColor(NewYearMenuTheme.MUTED)
            .setClientAutoSkip(540 / 0.8);

    private final LazyVerticalScrollView<VerticalLayout> historyScroll =
            new LazyVerticalScrollView<>(VerticalLayout.class)
                    .setSize(new V3(
                            HISTORY_WIDTH,
                            HISTORY_HEIGHT
                    ));

    private final Set<UUID> historyIds = new HashSet<>();

    private String historyCursor;
    private boolean hasMoreHistory;
    private boolean historyFailed;
    private boolean showingHistory;

    private double activeHeight = HEIGHT;

    public OrdersMenu(Consumer<String> historyLoader) {
        this.historyLoader = historyLoader;

        ordersTab.registerEvent(
                ButtonLeftActionEvent.class,
                event -> selectTab(false)
        );

        historyTab.registerEvent(
                ButtonLeftActionEvent.class,
                event -> selectTab(true)
        );

        historyButton.registerEvent(
                ButtonLeftActionEvent.class,
                event -> refreshHistory()
        );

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

        historyScroll.getLayout().setSpacing(8);
        historyScroll.setDisableBarOnInactive(true);
        historyScroll.getLoadingElement().setEnabled(false);

        historyScroll.setHasMoreData(
                () -> hasMoreHistory && !historyFailed
        );

        historyScroll.setOnLoadMore(() -> {
            historyButton.setActiveInstant(false);
            historyButton.setText("Загрузка...");
            historyEmptyText.setEnabled(false);

            historyLoader.accept(historyCursor);
        });

        Wrapper historyWrapper = new Wrapper(historyScroll);
        historyWrapper.setPos(new V3(INSET, 104));

        historyPane.addChild(
                label("Ваши доставки", 18, 76, 0.94)
                        .setFont(Font.MINECRAFT_FIVE)
                        .setColor(NewYearMenuTheme.TITLE),
                historyCount,
                historyWrapper,
                historyEmptyText
        );

        panel.addChild(
                currentPane,
                historyPane,
                ordersTab,
                historyTab,
                historyButton
        );

        getRootElement().addChild(panel);

        setHeader("Доставка подарков");

        NewYearTooltips.text(
                historyButton,
                "Обновить историю доставок",
                NewYearTooltips.Style.CHRISTMAS_3
        );

        resetHistory(true);

        showState(
                "Загрузка заказов",
                "Получаем данные о доступных доставках"
        );

        selectTab(false);
        TutorialSequence info = new TutorialSequence("new-year-orders");
        addTutorialSequence(info);
        setInfoSequence(info);
    }

    public void prepareOpen() {
        resetHistory(true);

        urgentCard.update(null);
        normalCard.update(null);

        showState(
                "Загрузка заказов",
                "Получаем данные о доступных доставках"
        );

        selectTab(false);
    }

    public void setPayload(OrdersMenuPayload payload) {
        if (payload == null) {
            return;
        }

        if (payload.isOpen() || !payload.isHistoryPage()) {
            if (!payload.isHistoryPage()
                    && payload.getError() != null) {
                showState(
                        "Не удалось загрузить заказы",
                        plain(payload.getError())
                );
            } else {
                updateActive(payload);
            }
        }

        if (!payload.isHistoryPage()) {
            return;
        }

        if (payload.getError() != null) {
            historyFailed(payload.getError());
            return;
        }

        appendHistory(payload);
    }

    public void tick() {
        urgentCard.tick();
    }

    public void historyFailed(String message) {
        historyFailed = true;

        historyScroll.finishLoading();
        historyScroll.getLoadingElement().setEnabled(false);

        historyButton.setActiveInstant(true);
        historyButton.setText("Повторить");

        if (historyIds.isEmpty()) {
            historyEmptyText.setValue(plain(message));
            historyEmptyText.setEnabled(true);
        }

        NewYearTooltips.text(
                historyButton,
                plain(message) + "\nНажмите, чтобы повторить загрузку",
                NewYearTooltips.Style.CHRISTMAS_3
        );
    }

    private void selectTab(boolean history) {
        showingHistory = history;

        currentPane.setEnabled(!history);
        historyPane.setEnabled(history);

        ordersTab.setButtonColor(
                history ? NewYearMenuTheme.NEUTRAL : NewYearMenuTheme.PRIMARY
        );

        historyTab.setButtonColor(
                history ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL
        );

        historyButton.setEnabled(history);

        updatePanelHeight();
    }

    private void updatePanelHeight() {
        panel.setSize(new V3(
                WIDTH,
                showingHistory ? HEIGHT : activeHeight
        ));
    }

    private void refreshHistory() {
        if (!showingHistory || historyScroll.isLoading()) {
            return;
        }

        if (historyFailed) {
            historyFailed = false;
            hasMoreHistory = true;
            historyScroll.manualLoading();
            return;
        }

        resetHistory(false);
        historyScroll.manualLoading();
    }

    private void resetHistory(boolean waitingForInitialPage) {
        hasMoreHistory = false;
        historyFailed = false;

        historyScroll.finishLoading();
        historyScroll.clearChildren();
        historyScroll.setScrollProgress(0);
        historyScroll.getLoadingElement().setEnabled(false);

        historyIds.clear();
        historyCursor = null;

        hasMoreHistory = !waitingForInitialPage;

        historyButton.setActiveInstant(!waitingForInitialPage);
        historyButton.setText(
                waitingForInitialPage ? "Загрузка..." : "Обновить"
        );

        historyCount.setValue("");

        historyEmptyText.setValue(
                waitingForInitialPage
                        ? "Загрузка истории..."
                        : "Здесь появятся ваши доставки"
        );

        historyEmptyText.setEnabled(true);

        NewYearTooltips.text(
                historyButton,
                "Обновить историю доставок",
                NewYearTooltips.Style.CHRISTMAS_3
        );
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
                    "Доставки доступны ночью",
                    "Возвращайтесь ночью, чтобы доставлять подарки"
            );
            return;
        }

        if (urgent == null && normal == null) {
            showState(
                    "Пока нет доступных доставок",
                    "Новые заказы появятся здесь автоматически"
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

    private void appendHistory(OrdersMenuPayload payload) {
        List<DeliveryOrderView> entries = payload.getHistory() == null
                ? Collections.emptyList()
                : payload.getHistory();

        String nextCursor = payload.getHistoryCursor();

        if (payload.isHasMoreHistory()
                && (nextCursor == null
                || nextCursor.equals(historyCursor)
                || entries.isEmpty())) {
            historyFailed("Не удалось загрузить следующую страницу");
            return;
        }

        List<AbstractElement<?>> elements = new ArrayList<>();

        for (DeliveryOrderView entry : entries) {
            if (entry != null
                    && entry.getId() != null
                    && historyIds.add(entry.getId())) {
                elements.add(new HistoryRow(entry));
            }
        }

        if (payload.isHasMoreHistory() && elements.isEmpty()) {
            historyFailed("Сервер вернул повторяющуюся страницу истории");
            return;
        }

        historyCursor = nextCursor;
        hasMoreHistory = payload.isHasMoreHistory();
        historyFailed = false;

        if (!historyScroll.isLoading()) {
            historyScroll.startLoading();
        }

        historyScroll.onBatchReceived(elements);
        historyScroll.getLoadingElement().setEnabled(false);

        historyButton.setActiveInstant(true);
        historyButton.setText("Обновить");

        NewYearTooltips.text(
                historyButton,
                "Обновить историю доставок",
                NewYearTooltips.Style.CHRISTMAS_3
        );

        historyCount.setValue(
                "Всего §f" + payload.getHistoryTotal()
        );

        historyEmptyText.setValue(
                "Здесь появятся ваши доставки"
        );

        historyEmptyText.setEnabled(historyIds.isEmpty());

        if (hasMoreHistory
                && !elements.isEmpty()
                && historyScroll.getLayout().getSizeY() <= historyScroll.getSizeY()) {
            historyScroll.loadNextBatch();
        }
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

        return value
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
            lines.add("§7Редкость " + view.getGiftRarity().getColoredDisplayName());
        }
        if (view.getGiftLevel() > 0) {
            lines.add("§7Уровень §f" + view.getGiftLevel());
        }
        if (view.getWrapping() != null) {
            lines.add("§7Упаковка §f" + view.getWrapping().getDisplayName());
        }
        return lines;
    }

    private static List<String> historyDetails(DeliveryOrderView entry) {
        List<String> lines = requirementLines(entry);
        lines.add(entry.getKind() == DeliveryOrderView.Kind.URGENT ? "§eСрочная доставка" : "§7Обычная доставка");
        return lines;
    }

    private static String giftName(DeliveryOrderView view) {
        String name = plain(view.getGiftDisplayName());
        return name.isEmpty() ? "Подарок" : name;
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
                    urgent ? "Срочная доставка" : "Обычная доставка"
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
                            ? "Доплата к обычной награде за доставку.\n" + "Чем быстрее выполнен заказ, " + "тем выше процент."
                            : "Награда зависит от стоимости " + "доставленного подарка.",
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
                                ? "Ожидаем срочную доставку"
                                : "Ожидаем адрес доставки"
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
                    urgent ? giftName(view) : "Любой подарок",
                    CARD_WIDTH - 88 - 220
            );

            requirements.setValue(String.join("\n", requirementLines(view)));
            distance.setPos(new V3(88, urgent ? 132 : 82));
            progressTrack.setPos(new V3(16, 154));
            progress.setPos(new V3(16, 154));

            distance.setValue(
                    view.getDistance() < 0
                            ? "На другой локации"
                            : "До цели §f" + Math.round(view.getDistance()) + " §7м"
            );

            if (!urgent) {
                payment.setValue("§7По цене подарка");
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
                return "Любой подарок\n" + "Подходит любой подарок из вашего инвентаря";
            }

            return giftName(view) + "\n" + String.join("\n", requirementLines(view)) + "\n§7Создайте подарок или возьмите готовый с нужным содержимым" + "\n§7Доставьте его до окончания времени";
        }

        private String destinationTooltip() {
            if (view == null) {
                return null;
            }

            return "Цель доставки\n" + "X: " + view.getTargetX() + "  Y: " + view.getTargetY() + "  Z: " + view.getTargetZ() + (view.getDistance() < 0
                    ? "\nЛокация " + plain(view.getWorldId())
                    : "");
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
                            ? "Время вышло"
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
                    "§7Доплата §e+" + Math.round(bonus * 100) + "%"
            );
        }
    }

    private static final class HistoryRow extends CarvedRectangle {

        private HistoryRow(DeliveryOrderView entry) {
            setSize(new V3(HISTORY_WIDTH, 72));
            setCarveSize(2);
            setColor(NewYearMenuTheme.CARD);
            setOutlineColor(NewYearMenuTheme.BORDER);

            boolean urgent =
                    entry.getKind() == DeliveryOrderView.Kind.URGENT;

            boolean completed =
                    entry.getStatus() == DeliveryOrderView.Status.COMPLETED;

            Text gift = label("", 14, 10, 0.94)
                    .setFont(Font.MINECRAFT_FIVE);

            Text details = label("", 14, 42, 0.63);

            Text reward = rightText(14, 10, 0.82);

            Text dateAndStatus = rightText(14, 42, 0.6);

            fit(gift, "§f", giftName(entry), 420);

            String detailsValue = urgent
                    ? "Срочная доставка"
                    : "Обычная доставка";

            if (urgent && completed) {
                detailsValue += " · " + time(Math.max(0, entry.getElapsedMillis()) / 1000);
            }

            fit(
                    details,
                    urgent ? "§e" : "§7",
                    detailsValue,
                    330
            );

            String status;

            if (completed) {
                String rewardValue = plain(entry.getReward());

                fit(
                        reward,
                        "§a",
                        rewardValue.isEmpty()
                                ? ""
                                : rewardValue.startsWith("+")
                                ? rewardValue
                                : "+" + rewardValue,
                        190
                );

                status = "§aДоставлено";
            } else {
                reward.setValue("");

                status = entry.getStatus()
                        == DeliveryOrderView.Status.EXPIRED
                        ? "§cВремя истекло"
                        : "§7Отменено";
            }

            String date = new SimpleDateFormat(
                    "dd.MM, HH:mm",
                    Locale.ROOT
            ).format(new Date(entry.getFinishedAtMillis()));

            dateAndStatus.setValue(
                    "§7" + date + " §8· " + status
            );

            addChild(gift, details, reward, dateAndStatus);

            NewYearTooltips.content(
                    gift,
                    giftName(entry),
                    historyDetails(entry),
                    NewYearTooltips.Style.CHRISTMAS_3
            );

            if (completed) {
                List<String> lines = new ArrayList<>(Arrays.asList(
                        "§7Всего §f" + plain(entry.getReward())
                ));

                if (urgent
                        && entry.getExtraReward() != null
                        && !plain(entry.getExtraReward()).isEmpty()) {
                    lines.add(
                            "§7Доплата §e+" + plain(entry.getExtraReward())
                    );
                }

                NewYearTooltips.content(
                        reward,
                        "Награда за доставку",
                        lines,
                        NewYearTooltips.Style.CHRISTMAS_3
                );
            }
        }
    }
}
