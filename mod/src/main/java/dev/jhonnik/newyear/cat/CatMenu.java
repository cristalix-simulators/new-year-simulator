package dev.jhonnik.newyear.cat;

import dev.matswuuu.simulator.element.Wrapper;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.FeatureMenu;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.element.LoadingContainer;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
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
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CatMenu extends LoadingContainer {

    private static final double DEFAULT_WIDTH = 760;
    private static final double DEFAULT_HEIGHT = 498;
    private static final double GAP = 14;
    private static final double INSET = 14;
    private static final double CONTROL_HEIGHT = 38;
    private static final double SHOWCASE_WIDTH = 302;
    private static final double CARD_HEIGHT = 132;
    private static final double CARD_IMAGE = 72;
    private static final double SETTINGS_HEIGHT = 72;
    private static final int COLUMNS = 3;

    private static final String[] FILTERS = {
            "i18n.simulator.common.all",
            NewYearI18n.CAT_CAT_MENU_OWNED,
            NewYearI18n.COMMON_SNOWFLAKES,
            "i18n.simulator.quest.rewards",
            NewYearI18n.CAT_CAT_MENU_DONATE
    };

    private final DonateModal donateModal = new DonateModal();
    private final FeatureMenu menu;
    private final CatManager manager;

    // категории
    private final Switcher filters = new Switcher("");

    // витрина
    private final CarvedRectangle showcase = panel(NewYearMenuTheme.PANEL);
    private final CarvedRectangle previewFrame = panel(NewYearMenuTheme.CARD);
    private final Image preview = new Image();
    private final Text title = new Text();
    private final VerticalScrollView<VerticalLayout> details = new VerticalScrollView<>(VerticalLayout.class);
    private final Wrapper detailsWrapper;
    private final Text availability = new Text();
    private final Text description = new Text();
    private final Button action = new Button().setButtonColorInstant(NewYearMenuTheme.PRIMARY);
    private ButtonColor actionColor = NewYearMenuTheme.PRIMARY;
    private final Text selectHint = new Text(NewYearI18n.CAT_CAT_MENU_SELECT_CAT);
    private final Container settings = new Container();
    private final Rectangle settingsDivider = new Rectangle()
            .setColor(NewYearMenuTheme.BORDER.alpha(0.35))
            .setInteractive(false);
    private final Text statHeading = new Text(NewYearI18n.CAT_CAT_MENU_PLATE_STAT);
    private final Switcher statSwitcher = new Switcher("");
    private final List<CatManager.HudStat> stats = new ArrayList<>(Arrays.asList(CatManager.HudStat.values()));
    private final Button resetPosition = new Button("\uE0F1");

    // коллекция
    private final CarvedRectangle collectionPanel = panel(NewYearMenuTheme.PANEL);
    private final Text heading = new Text(NewYearI18n.CAT_CAT_MENU_YOUR_COLLECTION);
    private final Text counter = new Text();
    private final VerticalScrollView<GridLayout> scroll = new VerticalScrollView<>(GridLayout.class);
    private final Wrapper collectionWrapper;
    private final Text status = new Text();
    private final Map<String, Button> cards = new LinkedHashMap<>();

    private final Text balance = new Text();

    private CatPayload state;
    private String selectedId;
    private String detailCatId;
    private int filter;
    private boolean updatingSwitchers;
    private double layoutWidth;
    private double layoutHeight;
    private double cardWidth;

    public CatMenu(FeatureMenu menu, CatManager manager) {
        this.menu = menu;
        this.manager = manager;
        setSize(new V3(DEFAULT_WIDTH, DEFAULT_HEIGHT));
        menu.addModal(donateModal);

        setLoadingEnabled(false);

        // категории
        filters.setNames(Arrays.asList(FILTERS));
        filters.registerEvent(SwitcherUpdateEvent.class, event -> {
            if (updatingSwitchers || event.getIndex() == filter) {
                return;
            }
            filter = event.getIndex();
            selectedId = null;
            scroll.setScrollProgress(0);
            rebuild();
        });

        // витрина
        previewFrame.setCarveSize(2).setOriginAndAlign(Relative.TOP).addChild(preview);
        preview.setOriginAndAlign(Relative.CENTER).setInteractive(false).setEnabled(false);

        title.setFont(Font.MINECRAFT_FIVE).setScale(1.3).setColor(NewYearMenuTheme.TITLE);

        description.setColor(NewYearMenuTheme.MUTED).setLineHeight(17);
        details.getLayout().setSpacing(8).addChild(title, availability, description);
        details.setDisableBarOnInactive(true);
        details.setEnableScissor(true);
        details.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        details.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);

        action.registerEvent(ButtonLeftActionEvent.class, event -> act());
        NewYearTooltips.text(action, this::actionTooltip);

        selectHint.setColor(NewYearMenuTheme.MUTED).setOriginAndAlign(Relative.CENTER);
        statHeading.setColor(NewYearMenuTheme.MUTED);

        List<String> statNames = new ArrayList<>();
        for (CatManager.HudStat stat : stats) {
            statNames.add(stat.label);
        }
        statSwitcher.setNames(statNames);
        int statIndex = 0;
        for (Switcher.SwitcherElement option : statSwitcher.getSwitcherElements()) {
            NewYearTooltips.text(option, statTooltip(stats.get(statIndex++)));
        }
        statSwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            if (updatingSwitchers) {
                return;
            }
            int index = event.getIndex();
            if (index >= 0 && index < stats.size()) {
                manager.selectHudStat(stats.get(index));
            }
        });

        resetPosition.setButtonColor(NewYearMenuTheme.NEUTRAL);
        NewYearTooltips.text(resetPosition, NewYearI18n.CAT_CAT_MENU_RESET_POSITION_TOOLTIP);
        resetPosition.registerEvent(ButtonLeftActionEvent.class, event -> manager.resetPosition());

        detailsWrapper = new Wrapper(details);
        showcase.addChild(previewFrame, detailsWrapper, action, selectHint);
        settings.addChild(settingsDivider, statHeading, statSwitcher, resetPosition);

        // коллекция
        heading.setFont(Font.MINECRAFT_FIVE).setScale(1.2).setColor(NewYearMenuTheme.TITLE);
        counter.setColor(NewYearMenuTheme.MUTED).setOrigin(Relative.TOP_RIGHT);

        scroll.getLayout().setColumns(COLUMNS).setSpacing(10);
        scroll.setDisableBarOnInactive(true);
        scroll.setEnableScissor(true);
        scroll.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK).setPos(new V3(4, 0));
        scroll.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);

        status.setColor(NewYearMenuTheme.MUTED).setOriginAndAlign(Relative.CENTER);

        collectionWrapper = new Wrapper(scroll);
        collectionPanel.addChild(heading, counter, collectionWrapper, status);

        balance.setColor(NewYearMenuTheme.TITLE)
                .setOriginAndAlign(Relative.RIGHT)
                .setPos(new V3(-14, 0));
        NewYearTooltips.text(balance, NewYearI18n.CAT_CAT_MENU_BALANCE_TOOLTIP);

        addChild(filters, showcase, collectionPanel, settings);

        registerEvent(PreTransformEvent.class, event -> layout());
        layout();
        syncFilterSelection();
        updateStatSelection();
        updateSelection();
    }

    private static CarvedRectangle panel(gg.cristalix.enginex.color.Color color) {
        return new CarvedRectangle()
                .setColor(color)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .setCarveSize(4);
    }

    void updateStatSelection() {
        int index = stats.indexOf(manager.getHudStat());
        if (index < 0) {
            return;
        }
        updatingSwitchers = true;
        statSwitcher.setSelectedInstant(index, false);
        updatingSwitchers = false;
    }

    private void syncFilterSelection() {
        updatingSwitchers = true;
        filters.setSelectedInstant(filter, false);
        updatingSwitchers = false;
    }

    public void open() {
        updateStatSelection();
        syncFilterSelection();
        setEnabled(true);

        if (!isOwnInventory()) {
            reset();
            status.setValue(NewYearI18n.CAT_CAT_MENU_JOIN_WORLD);
            status.setEnabled(true);
            return;
        }

        balance.setValue(" —");
        menu.getHeader().getBackgroundCarved().addChild(balance);

        if (manager.getState() != null) {
            apply(manager.getState());
        }

        manager.refresh();
    }

    private boolean isOwnInventory() {
        return Enginex.getMinecraft().getPlayer() != null;
    }

    private boolean isVisiblePage() {
        return Enginex.getCurrentScreen() == menu;
    }

    public void apply(CatPayload state) {
        if (!isOwnInventory()) return;

        this.state = state;
        rebuild();
    }

    private boolean matches(CatPayload.Cat cat) {
        switch (filter) {
            case 1:
                return cat.isOwned();
            case 2:
                return cat.getSource() == CatPayload.Source.SNOWFLAKES;
            case 3:
                return cat.getSource() == CatPayload.Source.REWARD;
            case 4:
                return cat.getSource() == CatPayload.Source.DONATE;
            default:
                return true;
        }
    }

    private void rebuild() {
        double progress = scroll.getScrollProgress();

        cards.clear();
        scroll.getLayout().clearChildren();

        long owned = 0;

        if (state != null) {
            for (CatPayload.Cat cat : state.getCats()) {
                if (cat.isOwned()) owned++;
                if (!matches(cat)) continue;

                Button card = createCard(cat);
                cards.put(cat.getId(), card);
                scroll.getLayout().addChild(card);
            }

            counter.setValue(SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_COLLECTED_COUNT, owned, state.getCats().size()));
            balance.setValue(" " + state.getBalance());
        } else {
            counter.setValue("");
            balance.setValue("—");
        }

        if (!cards.containsKey(selectedId)) {
            selectedId = cards.isEmpty() ? null : cards.keySet().iterator().next();
        }

        status.setValue(state == null
                ? NewYearI18n.COMMON_LOADING
                : cards.isEmpty() ? NewYearI18n.CAT_CAT_MENU_CATEGORY_EMPTY : "");
        status.setEnabled(!status.getValue().isEmpty());

        syncFilterSelection();
        layoutWidth = 0;
        layout();
        updateSelection();
        scroll.setScrollProgress(progress);
    }

    private Button createCard(CatPayload.Cat cat) {
        Button card = new Button().setSize(new V3(cardWidth, CARD_HEIGHT));

        Image image = new Image()
                .setSize(new V3(CARD_IMAGE, CARD_IMAGE))
                .setOriginAndAlign(Relative.TOP)
                .setPos(new V3(0, 10))
                .setInteractive(false);

        card.setText(cat.getTitle());
        card.getTextElement()
                .setOriginAndAlign(Relative.TOP)
                .setPos(new V3(0, 86));

        Color gradient = sourceGradient(cat.getSource());
        if (gradient != null) {
            card.setOutlineGradientHeight(1).setOutlineGradientColor(gradient);
        }
        card.addChild(image);

        List<String> tooltipLines = new ArrayList<>();
        tooltipLines.add(availabilityText(cat));
        if (needsSnowflakes(cat)) {
            tooltipLines.add(NewYearI18n.COMMON_NOT_ENOUGH_SNOWFLAKES);
        }
        if (cat.getDescription() != null && !cat.getDescription().trim().isEmpty()) {
            tooltipLines.add("\u0000nye-description");
            tooltipLines.add(cat.getDescription());
        }
        NewYearTooltips.content(card, cat.getTitle(), tooltipLines, NewYearTooltips.Style.CHRISTMAS_2);

        card.registerEvent(ButtonLeftActionEvent.class, event -> {
            selectedId = cat.getId();
            updateSelection();
        });

        manager.showImage(image, cat, false);
        return card;
    }

    private CatPayload.Cat selected() {
        if (state == null || selectedId == null) return null;

        for (CatPayload.Cat cat : state.getCats()) {
            if (selectedId.equals(cat.getId())) return cat;
        }

        return null;
    }

    private void updateSelection() {
        for (Map.Entry<String, Button> entry : cards.entrySet()) {
            entry.getValue().setButtonColor(entry.getKey().equals(selectedId)
                    ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);
        }

        CatPayload.Cat cat = selected();

        title.setValue(cat == null ? "" : cat.getTitle());
        availability.setValue(cat == null ? "" : availabilityText(cat));
        description.setValue(cat == null ? "" : descriptionText(cat));
        String nextId = cat == null ? null : cat.getId();
        if (!Objects.equals(detailCatId, nextId)) {
            detailCatId = nextId;
            details.setScrollProgress(0);
        }

        previewFrame.setEnabled(cat != null);
        selectHint.setEnabled(cat == null);
        detailsWrapper.setEnabled(cat != null);
        action.setEnabled(cat != null);
        manager.showImage(preview, cat, true);
        updateAction();
    }

    private static Color sourceGradient(CatPayload.Source source) {
        switch (source) {
            case REWARD:
                return Palette.BLUE;
            case DONATE:
                return AbstractMenu.FEATURE_BUTTON.getDefaultColor();
            default:
                return null;
        }
    }

    private String availabilityText(CatPayload.Cat cat) {
        if (cat.isOwned()) {
            return cat.getId().equals(state.getEquippedCatId())
                    ? NewYearI18n.CAT_CAT_MENU_CURRENTLY_EQUIPPED : NewYearI18n.CAT_CAT_MENU_IN_COLLECTION;
        }
        switch (cat.getSource()) {
            case SNOWFLAKES:
                return SimulatorI18n.of(NewYearI18n.CAT_PRICE, new BigNumber(cat.getPrice()).getFormatted());
            case DONATE:
                return SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_DONATE_PRICE, sourceText(cat));
            default:
                return NewYearI18n.CAT_CAT_MENU_OBTAINED_AS_REWARD;
        }
    }

    private static String sourceText(CatPayload.Cat cat) {
        switch (cat.getSource()) {
            case SNOWFLAKES:
                return new BigNumber(cat.getPrice()).getFormatted() + " ";
            case DONATE:
                return new BigNumber(cat.getPrice()).getFormatted() + " ";
            default:
                return NewYearI18n.CAT_CAT_MENU_REWARD_ONLY;
        }
    }

    private static String descriptionText(CatPayload.Cat cat) {
        String text = cat.getDescription();
        return text == null || text.trim().isEmpty() ? NewYearI18n.CAT_CAT_MENU_COMPANION_HINT : text;
    }

    private static boolean needsSnowflakes(CatPayload.Cat cat) {
        return !cat.isOwned() && cat.getSource() == CatPayload.Source.SNOWFLAKES && !cat.isAffordable();
    }

    private String actionTooltip() {
        CatPayload.Cat cat = selected();
        if (cat == null || manager.isBusy()) {
            return "";
        }
        if (cat.isOwned()) {
            return cat.getId().equals(state.getEquippedCatId())
                    ? NewYearI18n.CAT_CAT_MENU_UNEQUIP_TOOLTIP : NewYearI18n.CAT_CAT_MENU_EQUIP_TOOLTIP;
        }
        switch (cat.getSource()) {
            case SNOWFLAKES:
                return needsSnowflakes(cat) ? NewYearI18n.COMMON_NOT_ENOUGH_SNOWFLAKES
                        : NewYearI18n.CAT_CAT_MENU_BUY_TOOLTIP;
            case DONATE:
                return NewYearI18n.CAT_CAT_MENU_DONATE_TOOLTIP;
            default:
                return NewYearI18n.CAT_CAT_MENU_REWARD_TOOLTIP;
        }
    }

    private static String statTooltip(CatManager.HudStat stat) {
        switch (stat) {
            case FLOWERS:
                return NewYearI18n.CAT_CAT_MENU_STAT_FLOWERS_TOOLTIP;
            case WOOD:
                return NewYearI18n.CAT_CAT_MENU_STAT_WOOD_TOOLTIP;
            case GIFTS:
                return NewYearI18n.CAT_CAT_MENU_STAT_GIFTS_TOOLTIP;
            default:
                return NewYearI18n.CAT_CAT_MENU_STAT_HIDE_TOOLTIP;
        }
    }

    public void updateAction() {
        CatPayload.Cat cat = selected();

        boolean enabled = isOwnInventory() && cat != null && !manager.isBusy();
        String text = NewYearI18n.CAT_CAT_MENU_SELECT_CAT;

        ButtonColor color = NewYearMenuTheme.PRIMARY;

        if (manager.isBusy()) {
            text = NewYearI18n.COMMON_LOADING;
        } else if (cat != null) {
            if (cat.isOwned()) {
                boolean equipped = cat.getId().equals(state.getEquippedCatId());
                text = equipped ? NewYearI18n.CAT_CAT_MENU_UNEQUIP : NewYearI18n.CAT_CAT_MENU_EQUIP;
            } else {
                switch (cat.getSource()) {
                    case SNOWFLAKES:
                        text = SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_BUY_FOR, sourceText(cat));
                        enabled &= cat.isAffordable();
                        color = AbstractMenu.SUCCESS_BUTTON;
                        break;
                    case DONATE:
                        text = SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_BUY_FOR, sourceText(cat));
                        color = AbstractMenu.FEATURE_BUTTON;
                        break;
                    default:
                        text = NewYearI18n.CAT_CAT_MENU_OBTAINED_AS_REWARD;
                        enabled = false;
                }
            }
        }

        if (!text.equals(action.getText())) {
            action.setText(text);
            fitLabel(action.getTextElement(), SHOWCASE_WIDTH - INSET * 2 - 16, 22);
        }

        action.setActiveInstant(enabled);
        if (actionColor != color) {
            actionColor = color;
            action.setButtonColorInstant(color);
        }
    }

    private void act() {
        final CatPayload.Cat cat = selected();

        if (!isOwnInventory() || cat == null || manager.isBusy()) return;

        if (cat.isOwned()) {
            manager.request(
                    cat.getId().equals(state.getEquippedCatId()) ? CatPayload.Action.UNEQUIP : CatPayload.Action.EQUIP,
                    cat.getId(),
                    0
            );
            return;
        }

        if (cat.getSource() == CatPayload.Source.SNOWFLAKES && cat.isAffordable()) {
            String formattedPrice = new BigNumber(cat.getPrice()).getFormatted();
            menu.confirm(
                    SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_BUY_CONFIRM, cat.getTitle(), formattedPrice),
                    confirmed -> {
                        CatPayload.Cat current = selected();
                        if (confirmed && isOwnInventory() && !manager.isBusy()
                                && current != null && current.getId().equals(cat.getId())
                                && current.getSource() == CatPayload.Source.SNOWFLAKES
                                && !current.isOwned() && current.isAffordable() && current.getPrice() == cat.getPrice()) {
                            manager.request(CatPayload.Action.BUY, cat.getId(), cat.getPrice());
                        }
                    }
            );
        } else if (cat.getSource() == CatPayload.Source.DONATE) {
            donateModal.setOnSuccessPurchase(() -> Enginex.getMinecraft().execute(manager::refresh));
            donateModal.load(cat.getProductId(), 1, false);
            donateModal.open();
        }
    }

    private void layout() {
        double width = getSizeX() > 0 ? getSizeX() : DEFAULT_WIDTH;
        double height = getSizeY() > 0 ? getSizeY() : DEFAULT_HEIGHT;
        if (width == layoutWidth && height == layoutHeight) return;
        layoutWidth = width;
        layoutHeight = height;

        // категории
        filters.setSize(new V3(width, CONTROL_HEIGHT));
        sizeSwitcher(filters, width, CONTROL_HEIGHT);

        double bodyY = CONTROL_HEIGHT + GAP;
        double bodyHeight = Math.max(1, height - bodyY - GAP - SETTINGS_HEIGHT);
        double collectionX = SHOWCASE_WIDTH + GAP;
        double collectionWidth = width - collectionX;
        double inner = SHOWCASE_WIDTH - INSET * 2;

        // витрина
        showcase.setPos(new V3(0, bodyY)).setSize(new V3(SHOWCASE_WIDTH, bodyHeight));

        double previewSize = Math.max(96, Math.min(150, bodyHeight * 0.32));
        previewFrame.setPos(new V3(0, INSET)).setSize(new V3(previewSize, previewSize));
        preview.setSize(new V3(previewSize - 12, previewSize - 12));

        double detailsY = INSET + previewSize + 12;
        double actionY = bodyHeight - INSET - CONTROL_HEIGHT;
        double detailsWidth = inner - details.getBar().getPosX() - details.getBar().getSizeX();
        double textWidth = detailsWidth - 16;

        details.setSize(new V3(detailsWidth, Math.max(1, actionY - detailsY - 8)));
        detailsWrapper.setPos(new V3(INSET, detailsY))
                .setSize(details.getSize().add(new V3(details.getBar().getPosX() + details.getBar().getSizeX(), 0)));
        title.setClientAutoSkip(textWidth / (2 * 1.3));
        availability.setClientAutoSkip(textWidth / 2);
        description.setClientAutoSkip(textWidth / 2);
        selectHint.setClientAutoSkip(inner / 2);
        action.setPos(new V3(INSET, actionY)).setSize(new V3(inner, CONTROL_HEIGHT));

        settings.setPos(new V3(0, height - SETTINGS_HEIGHT)).setSize(new V3(width, SETTINGS_HEIGHT));
        settingsDivider.setPos(new V3(INSET, 0)).setSize(new V3(width - INSET * 2, 1));

        double controlY = SETTINGS_HEIGHT - CONTROL_HEIGHT;
        double resetX = width - INSET - CONTROL_HEIGHT;
        statHeading.setPos(new V3(INSET, 8));
        statSwitcher.setPos(new V3(INSET, controlY)).setSize(new V3(resetX - GAP - INSET, CONTROL_HEIGHT));
        sizeSwitcher(statSwitcher, resetX - GAP - INSET, CONTROL_HEIGHT);
        resetPosition.setPos(new V3(resetX, controlY)).setSize(new V3(CONTROL_HEIGHT, CONTROL_HEIGHT));

        collectionPanel.setPos(new V3(collectionX, bodyY)).setSize(new V3(collectionWidth, bodyHeight));
        heading.setPos(new V3(INSET, 12));
        counter.setPos(new V3(collectionWidth - INSET, 14));

        double scrollWidth = collectionWidth - INSET * 2 - 4 - scroll.getBar().getSizeX();
        scroll.setSize(new V3(scrollWidth, Math.max(1, bodyHeight - 40 - INSET)));
        collectionWrapper.setPos(new V3(INSET, 40))
                .setSize(scroll.getSize().add(new V3(scroll.getBar().getPosX() + scroll.getBar().getSizeX(), 0)));
        status.setClientAutoSkip((collectionWidth - 40) / 2);

        cardWidth = Math.floor((scrollWidth - 10 * (COLUMNS - 1)) / COLUMNS);
        for (Button card : cards.values()) {
            card.setSize(new V3(cardWidth, CARD_HEIGHT));
            Text label = card.getTextElement();
            label.setClientAutoSkip((cardWidth - 12) / 2);
            fitLabel(label, cardWidth - 12, 34);
        }
    }

    private static void sizeSwitcher(Switcher switcher, double width, double height) {
        double segment = width / switcher.getSwitcherElements().size();
        switcher.getSwitcherElements().forEach(element -> {
            element.setSize(new V3(segment, height));
            fitLabel(element.getText(), segment - 14, height - 8);
        });
    }

    private static void fitLabel(Text text, double maxWidth, double maxHeight) {
        text.setScale(Math.min(1, Math.min(maxWidth / Math.max(1, text.getSizeX()),
                maxHeight / Math.max(1, text.getSizeY()))));
    }

    public void showError(String message) {
        if (state == null || cards.isEmpty()) {
            status.setValue(message);
            status.setEnabled(true);
        }
        if (isVisiblePage()) {
            menu.raiseError(message);
        }
    }

    public void reset() {
        state = null;
        selectedId = null;
        detailCatId = null;
        filter = 0;

        cards.clear();
        scroll.getLayout().clearChildren();

        counter.setValue("");
        balance.setValue("—");
        status.setValue("");
        status.setEnabled(false);

        syncFilterSelection();
        updateSelection();
    }
}
