package dev.jhonnik.newyear.gift.delivery.order.menu;

import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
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
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public final class OrdersMenu extends AbstractMenu {

    private static final double WIDTH = 620;
    private static final double HISTORY_WIDTH = 578;

    private final Consumer<String> historyLoader;

    private final VerticalLayout activeLayout = new VerticalLayout()
            .setSpacing(8);

    private final ActiveCard normalCard = new ActiveCard(false);
    private final ActiveCard urgentCard = new ActiveCard(true);

    private final Container activeEmpty = new Container()
            .setSize(new V3(WIDTH, 44));

    private final Text activeEmptyText = new Text()
            .setScale(0.85)
            .setOriginAndAlign(Relative.CENTER);

    private final Text historyEmptyText = new Text()
            .setScale(0.85)
            .setOriginAndAlign(Relative.CENTER);

    private final Button historyButton = new Button("Обновить")
            .setSize(new V3(120, 26))
            .setButtonColor(NEUTRAL_BUTTON)
            .setOriginAndAlign(Relative.TOP_RIGHT);

    private final LazyVerticalScrollView<VerticalLayout> historyScroll =
            new LazyVerticalScrollView<>(VerticalLayout.class)
                    .setSize(new V3(HISTORY_WIDTH, 210));

    private final Set<UUID> historyIds = new HashSet<>();

    private String historyCursor;
    private boolean hasMoreHistory;
    private boolean historyFailed;

    public OrdersMenu(Consumer<String> historyLoader) {
        this.historyLoader = historyLoader;

        activeEmptyText.setValue("§7Загрузка доставок…");
        activeEmpty.addChild(activeEmptyText);
        activeLayout.addChild(activeEmpty);

        Container historyHeading = new Container()
                .setSize(new V3(WIDTH, 26))
                .addChild(
                        getTitleElement("История", WIDTH - 134)
                                .setPos(new V3(0, 5)),
                        historyButton
                );

        historyScroll.getLayout().setSpacing(6);
        historyScroll.getBar().setColor(SCROLL_BAR);
        historyScroll.getHandle().setColor(SCROLL_HANDLE);
        historyScroll.setDisableBarOnInactive(true);
        historyScroll.getLoadingElement().setEnabled(false);

        historyScroll.setHasMoreData(
                () -> hasMoreHistory && !historyFailed
        );

        historyScroll.setOnLoadMore(() -> {
            historyButton.setActiveInstant(false);
            historyEmptyText.setEnabled(false);
            historyLoader.accept(historyCursor);
        });

        Wrapper scrollWrapper = new Wrapper(historyScroll);
        scrollWrapper.setPos(new V3(14, 14));

        CarvedRectangle historyPanel = new CarvedRectangle()
                .setSize(new V3(WIDTH, 238))
                .setCarveSize(2)
                .setColor(BACKGROUND_COLOR)
                .addChild(scrollWrapper, historyEmptyText);

        historyButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (historyScroll.isLoading()) {
                return;
            }

            if (historyFailed) {
                historyFailed = false;
                historyScroll.manualLoading();
                return;
            }

            resetHistory();
            historyScroll.manualLoading();
        });

        VerticalLayout content = new VerticalLayout()
                .setSpacing(14)
                .addChild(
                        getTitleElement("Сейчас", WIDTH),
                        activeLayout,
                        historyHeading,
                        historyPanel
                );

        getRootElement().addChild(content);

        setHeader("Доставки");

        resetHistory();

        NewYearTooltips.apply(
                getRootElement(),
                NewYearTooltips.Style.CHRISTMAS_5
        );

        init();
    }

    @Override
    public String getTutorialId() {
        return "new-year-orders";
    }

    public void prepareOpen() {
        activeLayout.clearChildren();
        resetHistory();
    }

    public void setPayload(OrdersMenuPayload payload) {
        if (payload.isOpen() || !payload.isHistoryPage()) {
            updateActive(payload);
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
        historyScroll.finishLoading();
        historyScroll.getLoadingElement().setEnabled(false);

        historyFailed = true;
        historyButton.setActiveInstant(true);
        historyButton.getTextElement().setValue("Повторить");
        historyButton.setTooltip(message);

        if (historyIds.isEmpty()) {
            historyEmptyText.setValue("§7" + message);
            historyEmptyText.setEnabled(true);
        }
    }

    private void resetHistory() {
        historyScroll.finishLoading();
        historyScroll.clearChildren();
        historyScroll.setScrollProgress(0);
        historyScroll.getLoadingElement().setEnabled(false);

        historyIds.clear();
        historyCursor = null;
        hasMoreHistory = true;
        historyFailed = false;

        historyButton.setActiveInstant(true);
        historyButton.getTextElement().setValue("Обновить");
        historyButton.setTooltip("Обновить историю доставок");

        historyEmptyText.setValue("§7Здесь появятся ваши доставки");
        historyEmptyText.setEnabled(false);
    }

    private void updateActive(OrdersMenuPayload payload) {
        DeliveryOrderView normal = null;
        DeliveryOrderView urgent = null;

        for (DeliveryOrderView view : payload.getActive()) {
            if (view.getKind() == DeliveryOrderView.Kind.URGENT) {
                urgent = view;
            } else {
                normal = view;
            }
        }

        activeLayout.clearChildren();

        if (normal != null) {
            normalCard.update(normal);
            activeLayout.addChild(normalCard);
        }

        if (urgent != null) {
            urgentCard.update(urgent);
            activeLayout.addChild(urgentCard);
        }

        if (normal == null && urgent == null) {
            activeEmptyText.setValue(
                    payload.isNight()
                            ? "§7В этом мире сейчас нет доступных доставок"
                            : "§7Новые доставки появятся ночью"
            );

            activeLayout.addChild(activeEmpty);
        }
    }

    private void appendHistory(OrdersMenuPayload payload) {
        String nextCursor = payload.getHistoryCursor();

        if (payload.isHasMoreHistory()
                && (nextCursor == null || nextCursor.equals(historyCursor))) {
            historyFailed("Не удалось загрузить следующую страницу");
            return;
        }

        List<AbstractElement<?>> elements = new ArrayList<>();

        for (DeliveryOrderView entry : payload.getHistory()) {
            if (entry.getId() != null && historyIds.add(entry.getId())) {
                elements.add(new HistoryRow(entry));
            }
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
        historyButton.getTextElement().setValue("Обновить");
        historyButton.setTooltip("Обновить историю доставок");

        historyEmptyText.setValue("§7Здесь появятся ваши доставки");
        historyEmptyText.setEnabled(historyIds.isEmpty());

        // Следующая страница должна быть доступна и тогда,
        // когда полученные строки ещё не заполнили область прокрутки.
        if (hasMoreHistory
                && !payload.getHistory().isEmpty()
                && historyScroll.getLayout().getSize().getY()
                <= historyScroll.getSize().getY()) {
            historyScroll.loadNextBatch();
        }
    }

    private static Text text(double x, double y, double scale) {
        return new Text()
                .setScale(scale)
                .setPos(new V3(x, y));
    }

    private static Text rightText(double inset, double y, double scale) {
        return new Text()
                .setScale(scale)
                .setOriginAndAlign(Relative.TOP_RIGHT)
                .setPos(new V3(-inset, y));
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
        String original = plain(value);
        String shortened = original;

        element.setValue(color + shortened);

        while (!shortened.isEmpty()
                && element.getSize().getX()
                * element.getScale().getX() > width) {

            int end = shortened.offsetByCodePoints(
                    shortened.length(),
                    -1
            );

            shortened = shortened.substring(0, end);
            element.setValue(color + shortened + "…");
        }

        element.setTooltip(original);
    }

    private static String formatTime(long seconds) {
        return String.format(
                Locale.ROOT,
                "%02d:%02d",
                seconds / 60,
                seconds % 60
        );
    }

    private static final class ActiveCard extends CarvedRectangle {

        private final boolean urgent;

        private final Text heading = text(16, 10, 0.7);
        private final Text gift = text(16, 29, 0.95);
        private final Text distance = text(16, 51, 0.7);

        private final Text timer = rightText(16, 10, 0.8);
        private final Text payment = rightText(16, 31, 0.9);

        private final Rectangle progress = new Rectangle()
                .setPos(new V3(16, 68))
                .setSize(new V3(WIDTH - 32, 2));

        private DeliveryOrderView view;
        private long expiresAtNanos;

        private ActiveCard(boolean urgent) {
            this.urgent = urgent;

            setSize(new V3(WIDTH, 72));
            setCarveSize(2);
            setColor(SURFACE_DIM);

            Rectangle accent = new Rectangle()
                    .setSize(new V3(3, 72))
                    .setColor(urgent ? Palette.YELLOW : Palette.GREEN);

            heading.setValue(
                    urgent ? "§6Срочный заказ" : "§aОбычная доставка"
            );

            progress.setEnabled(urgent);

            addChild(
                    accent,
                    heading,
                    gift,
                    distance,
                    timer,
                    payment,
                    progress
            );

            NewYearTooltips.apply(
                    this,
                    NewYearTooltips.Style.CHRISTMAS_5
            );
        }

        private void update(DeliveryOrderView view) {
            this.view = view;

            expiresAtNanos = System.nanoTime()
                    + Math.max(0L, view.getRemainingMillis()) * 1_000_000L;

            fit(gift, "§f", view.getGiftDisplayName(), 365);

            distance.setValue(
                    view.getDistance() < 0
                            ? "§7Другой мир"
                            : "§7До трубы §f"
                            + Math.round(view.getDistance()) + " м"
            );

            if (!urgent) {
                timer.setValue("");
                payment.setValue("§7Оплата за подарок");
                payment.setTooltip(
                        "Обычная награда с учётом ваших бонусов и комбо"
                );
            }

            tick();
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

            double bonus = view.getMinBonus()
                    + (view.getMaxBonus() - view.getMinBonus()) * fraction;

            timer.setValue(
                    remaining == 0
                            ? "§7Завершается…"
                            : (seconds <= 10 ? "§c" : "§f")
                            + formatTime(seconds)
            );

            payment.setValue(
                    remaining == 0
                            ? ""
                            : "§7Доплата §6+"
                            + Math.round(bonus * 100) + "%"
            );

            payment.setTooltip(
                    "Доплата к обычной награде. "
                            + "Чем быстрее доставка, тем больше доплата."
            );

            progress.setSize(new V3(
                    (WIDTH - 32) * fraction,
                    2
            ));

            progress.setColor(
                    seconds <= 10 ? Palette.RED : Palette.YELLOW
            );
        }
    }

    private static final class HistoryRow extends CarvedRectangle {

        private HistoryRow(DeliveryOrderView entry) {
            setSize(new V3(HISTORY_WIDTH, 58));
            setCarveSize(2);
            setColor(SURFACE_DIM);

            boolean urgent = entry.getKind()
                    == DeliveryOrderView.Kind.URGENT;

            boolean completed = entry.getStatus()
                    == DeliveryOrderView.Status.COMPLETED;

            Text gift = text(14, 10, 0.9);
            Text description = text(14, 34, 0.7);
            Text result = rightText(14, 10, 0.85);
            Text date = rightText(14, 34, 0.7);

            fit(gift, "§f", entry.getGiftDisplayName(), 330);

            String descriptionValue = urgent
                    ? "Срочный заказ"
                    : "Обычная доставка";

            if (urgent && completed) {
                descriptionValue += " · за "
                        + formatTime(entry.getElapsedMillis() / 1000L);
            }

            fit(description, "§7", descriptionValue, 330);

            if (completed) {
                fit(result, "§a", "+" + entry.getReward(), 190);

                if (urgent && entry.getExtraReward() != null) {
                    result.setTooltip(
                            "Всего: " + entry.getReward()
                                    + "\nДоплата за заказ: +"
                                    + entry.getExtraReward()
                    );
                }
            } else {
                result.setValue(
                        entry.getStatus() == DeliveryOrderView.Status.EXPIRED
                                ? "§cВремя истекло"
                                : "§7Отменён"
                );
            }

            date.setValue("§7" + new SimpleDateFormat(
                    "dd.MM · HH:mm",
                    Locale.ROOT
            ).format(new Date(entry.getFinishedAtMillis())));

            addChild(gift, description, result, date);

            NewYearTooltips.apply(
                    this,
                    NewYearTooltips.Style.CHRISTMAS_5
            );
        }
    }
}