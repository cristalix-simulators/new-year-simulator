package dev.jhonnik.newyear.cat;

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
import gg.cristalix.enginex.color.palette.Palette;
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
    private static final double DEFAULT_HEIGHT = 476;
    private static final double GAP = 14;
    private static final double INSET = 14;
    private static final double FILTER_HEIGHT = 34;
    private static final double SHOWCASE_WIDTH = 290;
    private static final double CARD_HEIGHT = 150;
    private static final double CARD_IMAGE = 84;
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
    private final Text source = new Text();
    private final VerticalScrollView<VerticalLayout> details = new VerticalScrollView<>(VerticalLayout.class);
    private final Text description = new Text();
    private final Button action = new Button();
    private final Rectangle plateDivider = new Rectangle();
    private final Text statHeading = new Text(NewYearI18n.CAT_CAT_MENU_PLATE_STAT);
    private final Switcher statSwitcher = new Switcher("");
    private final List<CatManager.HudStat> stats = new ArrayList<>(Arrays.asList(CatManager.HudStat.values()));
    private final Button resetPosition = new Button(NewYearI18n.CAT_CAT_MENU_RESET_POSITION);

    // коллекция
    private final CarvedRectangle collectionPanel = panel(NewYearMenuTheme.PANEL);
    private final Text heading = new Text(NewYearI18n.CAT_CAT_MENU_YOUR_COLLECTION);
    private final Text counter = new Text();
    private final VerticalScrollView<GridLayout> scroll = new VerticalScrollView<>(GridLayout.class);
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
        previewFrame.setOriginAndAlign(Relative.TOP).addChild(preview);
        preview.setOriginAndAlign(Relative.CENTER).setInteractive(false).setEnabled(false);

        title.setFont(Font.MINECRAFT_FIVE).setScale(1.4).setColor(NewYearMenuTheme.TITLE).setOrigin(Relative.TOP);
        source.setOrigin(Relative.TOP);

        description.setColor(NewYearMenuTheme.MUTED).setLineHeight(17);
        details.getLayout().addChild(description);
        details.setDisableBarOnInactive(true);
        details.setEnableScissor(true);
        details.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        details.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);

        action.setButtonColor(NewYearMenuTheme.PRIMARY);
        action.registerEvent(ButtonLeftActionEvent.class, event -> act());

        plateDivider.setColor(NewYearMenuTheme.BORDER).setInteractive(false);
        statHeading.setColor(NewYearMenuTheme.MUTED);

        List<String> statNames = new ArrayList<>();
        for (CatManager.HudStat stat : stats) {
            statNames.add(stat.label);
        }
        statSwitcher.setNames(statNames);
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
        resetPosition.setTooltip(NewYearI18n.CAT_CAT_MENU_RESET_POSITION_TOOLTIP);
        resetPosition.registerEvent(ButtonLeftActionEvent.class, event -> manager.resetPosition());

        showcase.addChild(previewFrame, title, source, details, action, plateDivider, statHeading, statSwitcher, resetPosition);

        // коллекция
        heading.setFont(Font.MINECRAFT_FIVE).setScale(1.2).setColor(NewYearMenuTheme.TITLE);
        counter.setColor(NewYearMenuTheme.MUTED).setOrigin(Relative.TOP_RIGHT);

        scroll.getLayout().setColumns(COLUMNS).setSpacing(10);
        scroll.setDisableBarOnInactive(true);
        scroll.setEnableScissor(true);
        scroll.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        scroll.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);

        status.setColor(NewYearMenuTheme.MUTED).setOriginAndAlign(Relative.CENTER);

        collectionPanel.addChild(heading, counter, scroll, status);

        balance.setColor(NewYearMenuTheme.TITLE)
                .setOriginAndAlign(Relative.RIGHT)
                .setPos(new V3(-14, 0));
        balance.setTooltip(NewYearI18n.CAT_CAT_MENU_YOUR_SNOWFLAKES);

        addChild(filters, showcase, collectionPanel);

        registerEvent(PreTransformEvent.class, event -> layout());
        layout();
        syncFilterSelection();
        updateStatSelection();
        updateAction();
    }

    private static CarvedRectangle panel(gg.cristalix.enginex.color.Color color) {
        return new CarvedRectangle()
                .setColor(color)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .setCarveSize(2);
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

    /** Карточка коллекции: котик, имя и отметка (надет / в коллекции / цена / за награду). */
    private Button createCard(CatPayload.Cat cat) {
        boolean equipped = cat.getId().equals(state.getEquippedCatId());
        String mark = equipped ? NewYearI18n.CAT_CAT_MENU_EQUIPPED
                : cat.isOwned() ? NewYearI18n.CAT_CAT_MENU_IN_COLLECTION : sourceText(cat);

        Button card = new Button().setSize(new V3(cardWidth, CARD_HEIGHT));

        Image image = new Image()
                .setSize(new V3(CARD_IMAGE, CARD_IMAGE))
                .setOriginAndAlign(Relative.TOP)
                .setPos(new V3(0, 10))
                .setInteractive(false);

        card.setText(cat.getTitle());
        card.getTextElement()
                .setOriginAndAlign(Relative.BOTTOM)
                .setPos(new V3(0, -32))
                .setClientAutoSkip((cardWidth - 12) / 2);

        Text badge = new Text(mark)
                .setOriginAndAlign(Relative.BOTTOM)
                .setPos(new V3(0, -10))
                .setColor(equipped ? Palette.GREEN_LIGHT : cat.isOwned() ? Palette.GREEN : NewYearMenuTheme.MUTED)
                .setInteractive(false);

        List<String> tooltipLines = new ArrayList<>();
        tooltipLines.add(mark);
        if (cat.getSource() == CatPayload.Source.SNOWFLAKES && !cat.isOwned()) {
            tooltipLines.add(SimulatorI18n.of(NewYearI18n.CAT_PRICE, cat.getPrice()));
        }
        tooltipLines.add("\u0000nye-description");
        tooltipLines.add(acquisitionText(cat));
        NewYearTooltips.content(card, cat.getTitle(), tooltipLines, NewYearTooltips.Style.CHRISTMAS_1);

        card.addChild(image, badge);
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
        description.setValue(cat == null ? "" : acquisitionText(cat));
        source.setValue(cat == null ? "" : cat.getId().equals(state.getEquippedCatId())
                ? NewYearI18n.CAT_CAT_MENU_CURRENTLY_EQUIPPED
                : cat.isOwned() ? NewYearI18n.CAT_CAT_MENU_ALREADY_OWNED : sourceText(cat));
        source.setColor(cat != null && cat.isOwned() ? Palette.GREEN_LIGHT : NewYearMenuTheme.TITLE);

        String nextId = cat == null ? null : cat.getId();
        if (!Objects.equals(detailCatId, nextId)) {
            detailCatId = nextId;
            details.setScrollProgress(0);
        }

        manager.showImage(preview, cat, true);
        updateAction();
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

    private String acquisitionText(CatPayload.Cat cat) {
        String text = cat.getDescription();
        return text == null || text.isEmpty() ? NewYearI18n.CAT_CAT_MENU_COMPANION_HINT : text;
    }

    public void updateAction() {
        CatPayload.Cat cat = selected();

        boolean enabled = isOwnInventory() && cat != null && !manager.isBusy();
        String text = NewYearI18n.CAT_CAT_MENU_SELECT_CAT;

        action.setButtonColor(NewYearMenuTheme.PRIMARY);

        if (manager.isBusy()) {
            text = NewYearI18n.COMMON_LOADING;
        } else if (cat != null) {
            if (cat.isOwned()) {
                boolean equipped = cat.getId().equals(state.getEquippedCatId());
                text = equipped ? NewYearI18n.CAT_CAT_MENU_UNEQUIP : NewYearI18n.CAT_CAT_MENU_EQUIP;
                action.setButtonColor(equipped ? NewYearMenuTheme.NEUTRAL : NewYearMenuTheme.PRIMARY);
            } else {
                switch (cat.getSource()) {
                    case SNOWFLAKES:
                        text = SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_BUY_FOR, sourceText(cat));
                        action.setButtonColor(AbstractMenu.SUCCESS_BUTTON);
                        break;
                    case DONATE:
                        text = SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_BUY_FOR, sourceText(cat));
                        action.setButtonColor(AbstractMenu.FEATURE_BUTTON);
                        break;
                    default:
                        text = NewYearI18n.CAT_CAT_MENU_OBTAINED_AS_REWARD;
                        enabled = false;
                }
            }
        }

        action.setText(text);
        action.setActiveInstant(enabled);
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

        if (cat.getSource() == CatPayload.Source.SNOWFLAKES) {
            menu.confirm(
                    SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_BUY_CONFIRM, cat.getTitle(), cat.getPrice()),
                    confirmed -> {
                        if (confirmed && isOwnInventory()) {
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
        filters.setSize(new V3(width, FILTER_HEIGHT));
        double segment = width / filters.getSwitcherElements().size();
        filters.getSwitcherElements().forEach(element -> element.setSizeX(segment));

        double bodyY = FILTER_HEIGHT + GAP;
        double bodyHeight = Math.max(1, height - bodyY);
        double collectionWidth = width - SHOWCASE_WIDTH - GAP;
        double inner = SHOWCASE_WIDTH - INSET * 2;

        // витрина
        showcase.setPos(new V3(0, bodyY)).setSize(new V3(SHOWCASE_WIDTH, bodyHeight));

        double previewSize = Math.max(96, Math.min(150, bodyHeight * 0.32));
        previewFrame.setPos(new V3(0, INSET)).setSize(new V3(previewSize, previewSize));
        preview.setSize(new V3(previewSize - 12, previewSize - 12));

        double titleY = INSET + previewSize + 10;
        title.setPos(new V3(SHOWCASE_WIDTH / 2, titleY)).setClientAutoSkip(inner / (2 * 1.4));
        source.setPos(new V3(SHOWCASE_WIDTH / 2, titleY + 28)).setClientAutoSkip(inner / 2);

        double plateHeight = 16 + 8 + 26 + 8 + 28;
        double plateY = bodyHeight - INSET - plateHeight;
        double actionY = plateY - 14 - 38;
        double detailsY = titleY + 52;

        details.setPos(new V3(INSET, detailsY)).setSize(new V3(inner, Math.max(1, actionY - detailsY - 8)));
        description.setClientAutoSkip((inner - 14) / 2);

        action.setPos(new V3(INSET, actionY)).setSize(new V3(inner, 38));

        plateDivider.setPos(new V3(INSET, plateY - 7)).setSize(new V3(inner, 1));
        statHeading.setPos(new V3(INSET, plateY));
        statSwitcher.setPos(new V3(INSET, plateY + 24)).setSize(new V3(inner, 26));
        double statSegment = inner / statSwitcher.getSwitcherElements().size();
        statSwitcher.getSwitcherElements().forEach(element -> element.setSizeX(statSegment));
        resetPosition.setPos(new V3(INSET, plateY + 24 + 26 + 8)).setSize(new V3(inner, 28));

        // коллекция
        collectionPanel.setPos(new V3(SHOWCASE_WIDTH + GAP, bodyY)).setSize(new V3(collectionWidth, bodyHeight));
        heading.setPos(new V3(INSET, 12));
        counter.setPos(new V3(collectionWidth - INSET, 14));

        double scrollWidth = collectionWidth - INSET * 2 + 6;
        scroll.setPos(new V3(INSET - 4, 40)).setSize(new V3(scrollWidth, Math.max(1, bodyHeight - 40 - INSET)));
        status.setClientAutoSkip((collectionWidth - 40) / 2);

        cardWidth = Math.floor((scrollWidth - 14 - 10 * (COLUMNS - 1)) / COLUMNS);
        for (Button card : cards.values()) {
            card.setSize(new V3(cardWidth, CARD_HEIGHT));
            card.getTextElement().setClientAutoSkip((cardWidth - 12) / 2);
        }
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

        manager.showImage(preview, null, true);

        title.setValue("");
        description.setValue("");
        source.setValue("");
        counter.setValue("");
        balance.setValue("—");
        status.setValue("");
        status.setEnabled(false);

        syncFilterSelection();
        updateAction();
    }
}
