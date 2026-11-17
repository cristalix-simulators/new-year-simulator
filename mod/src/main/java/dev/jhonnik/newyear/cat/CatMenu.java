package dev.jhonnik.newyear.cat;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.jhonnik.newyear.ui.FeatureMenu;
import dev.matswuuu.simulator.element.LoadingContainer;
import dev.matswuuu.simulator.number.BigNumber;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CatMenu extends LoadingContainer {

    private final DonateModal donateModal = new DonateModal();
    private final FeatureMenu menu;
    private final CatManager manager;

    private final VerticalScrollView<GridLayout> scroll =
            new VerticalScrollView<>(GridLayout.class);

    private final CarvedRectangle collectionPanel = panel();
    private final CarvedRectangle detailPanel = panel();
    private final CarvedRectangle previewPanel = panel().setColor(NewYearMenuTheme.PANEL);
    private final Text heading = new Text(NewYearI18n.CAT_CAT_MENU_YOUR_COLLECTION);
    private final Text balance = new Text();
    private final Text source = new Text();
    private final VerticalScrollView<VerticalLayout> details =
            new VerticalScrollView<>(VerticalLayout.class);
    private final Image preview = new Image();
    private final Text counter = new Text();
    private final Text title = new Text();
    private final Text description = new Text();
    private final Text status = new Text();

    private final Button action = new Button();
    private final Text statHeading = new Text(NewYearI18n.CAT_CAT_MENU_PLATE_STAT);
    private final Map<CatManager.HudStat, Button> statButtons = new EnumMap<>(CatManager.HudStat.class);
    private final Button resetPosition = new Button(NewYearI18n.CAT_CAT_MENU_RESET_POSITION);
    private final List<Button> tabs = new ArrayList<>();
    private final Map<String, Button> cards = new LinkedHashMap<>();

    private CatPayload state;
    private String selectedId;
    private String detailCatId;
    private int filter;
    private double layoutWidth;
    private double layoutHeight;

    public CatMenu(FeatureMenu menu, CatManager manager) {
        this.menu = menu;
        setSize(new V3(760, 476));
        this.manager = manager;
        menu.addModal(donateModal);

        setLoadingEnabled(false);

        scroll.getLayout().setColumns(3).setSpacing(10);
        scroll.setDisableBarOnInactive(true);
        scroll.setEnableScissor(true);
        details.setDisableBarOnInactive(true);
        details.setEnableScissor(true);
        details.getLayout().addChild(description);
        details.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
        details.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        scroll.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        scroll.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);

        heading.setFont(Font.MINECRAFT_FIVE).setScale(1.05).setColor(NewYearMenuTheme.TITLE);
        title.setFont(Font.MINECRAFT_FIVE).setColor(NewYearMenuTheme.TITLE)
                .setOriginAndAlign(Relative.TOP);
        source.setScale(0.85).setOriginAndAlign(Relative.TOP);
        description.setColor(NewYearMenuTheme.MUTED).setScale(0.8).setLineHeight(18);
        counter.setScale(0.9).setColor(NewYearMenuTheme.MUTED);
        status.setColor(NewYearMenuTheme.MUTED).setScale(0.85)
                .setOriginAndAlign(Relative.CENTER);

        balance.setScale(0.9)
                .setColor(NewYearMenuTheme.TITLE)
                .setOriginAndAlign(Relative.RIGHT)
                .setPos(new V3(-14, 0));
        balance.setTooltip(NewYearI18n.CAT_CAT_MENU_YOUR_SNOWFLAKES);
        preview.setOriginAndAlign(Relative.CENTER);
        previewPanel.setOriginAndAlign(Relative.TOP).addChild(preview);
        collectionPanel.addChild(scroll, status);
        detailPanel.addChild(previewPanel, title, source, details, action, resetPosition);

        preview.setInteractive(false);
        preview.setEnabled(false);

        action.setButtonColor(NewYearMenuTheme.PRIMARY);
        action.getTextElement().setScale(1);
        resetPosition.setButtonColor(NewYearMenuTheme.NEUTRAL);
        resetPosition.getTextElement().setScale(0.85);
        resetPosition.setTooltip(NewYearI18n.CAT_CAT_MENU_RESET_POSITION_TOOLTIP);
        resetPosition.registerEvent(ButtonLeftActionEvent.class, event -> manager.resetPosition());
        action.registerEvent(ButtonLeftActionEvent.class, event -> act());

        String[] names = {"i18n.simulator.common.all", NewYearI18n.CAT_CAT_MENU_OWNED, NewYearI18n.COMMON_SNOWFLAKES, "i18n.simulator.quest.rewards", NewYearI18n.CAT_CAT_MENU_DONATE};

        for (int i = 0; i < names.length; i++) {
            final int index = i;

            Button tab = new Button(names[i]);
            tab.getTextElement().setScale(0.95);

            tab.registerEvent(ButtonLeftActionEvent.class, event -> {
                if (filter == index) return;

                filter = index;
                selectedId = null;
                scroll.setScrollProgress(0);
                rebuild();
            });

            tabs.add(tab);
            addChild(tab);
        }

        statHeading.setScale(0.85).setColor(NewYearMenuTheme.MUTED);
        addChild(heading, counter, collectionPanel, detailPanel);
        collectionPanel.addChild(statHeading);
        for (CatManager.HudStat stat : CatManager.HudStat.values()) {
            Button button = new Button(stat.label);
            button.getTextElement().setScale(0.85);
            button.registerEvent(ButtonLeftActionEvent.class, event -> manager.selectHudStat(stat));
            statButtons.put(stat, button);
            collectionPanel.addChild(button);
        }
        updateStatSelection();

        registerEvent(PreTransformEvent.class, event -> layout());
        layout();
        updateAction();
    }

    private static CarvedRectangle panel() {
        return new CarvedRectangle().setColor(NewYearMenuTheme.CARD)
                .setCarveSize(3).setOutline(0);
    }

    void updateStatSelection() {
        statButtons.forEach((stat, button) -> button.setButtonColor(
                stat == manager.getHudStat() ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL
        ));
    }

    public void open() {
        updateStatSelection();
        setEnabled(true);

        if (!isOwnInventory()) {
            reset();
            status.setValue(NewYearI18n.CAT_CAT_MENU_JOIN_WORLD);
            status.setEnabled(true);
            return;
        }

        balance.setValue("\uE3C5 —");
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

                Button card = new Button();
                Image image = new Image()
                        .setSize(new V3(84, 84))
                        .setOriginAndAlign(Relative.TOP)
                        .setPos(new V3(0, 10));

                String mark = cat.getId().equals(state.getEquippedCatId())
                        ? NewYearI18n.CAT_CAT_MENU_EQUIPPED : cat.isOwned() ? NewYearI18n.CAT_CAT_MENU_IN_COLLECTION : sourceText(cat);
                Text badge = new Text(mark).setScale(0.85)
                        .setOriginAndAlign(Relative.BOTTOM).setPos(new V3(0, -10))
                        .setColor(cat.isOwned() ? Palette.GREEN : NewYearMenuTheme.MUTED);

                card.setText(cat.getTitle());
                card.getTextElement()
                        .setOriginAndAlign(Relative.BOTTOM)
                        .setPos(new V3(0, -32))
                        .setScale(0.95);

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

                cards.put(cat.getId(), card);
                scroll.getLayout().addChild(card);
                manager.showImage(image, cat, false);
            }

            counter.setValue(
                    SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_COLLECTED_COUNT, owned, state.getCats().size())
            );
            balance.setValue("\uE3C5 " + state.getBalance());
        } else {
            counter.setValue("");
            balance.setValue("—");
        }

        if (!cards.containsKey(selectedId)) {
            selectedId = cards.isEmpty()
                    ? null
                    : cards.keySet().iterator().next();
        }

        status.setValue(
                state == null
                        ? NewYearI18n.COMMON_LOADING
                        : cards.isEmpty() ? NewYearI18n.CAT_CAT_MENU_CATEGORY_EMPTY : ""
        );

        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).setButtonColor(
                    i == filter
                            ? NewYearMenuTheme.PRIMARY
                            : NewYearMenuTheme.NEUTRAL
            );
        }

        status.setEnabled(!status.getValue().isEmpty());
        layoutWidth = 0;
        layout();
        updateSelection();
        scroll.setScrollProgress(progress);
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
            entry.getValue().setButtonColor(
                    entry.getKey().equals(selectedId)
                            ? NewYearMenuTheme.PRIMARY
                            : NewYearMenuTheme.NEUTRAL
            );
        }

        CatPayload.Cat cat = selected();

        title.setValue(cat == null ? "" : cat.getTitle());
        description.setValue(cat == null ? "" : acquisitionText(cat));
        description.setTooltip(cat == null ? null : acquisitionText(cat));
        source.setValue(cat == null ? "" : cat.getId().equals(state.getEquippedCatId())
                ? NewYearI18n.CAT_CAT_MENU_CURRENTLY_EQUIPPED : cat.isOwned() ? NewYearI18n.CAT_CAT_MENU_ALREADY_OWNED : sourceText(cat));
        source.setColor(cat != null && cat.isOwned() ? Palette.GREEN : NewYearMenuTheme.TITLE);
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
                return new BigNumber(cat.getPrice()).getFormatted() + " \uE3C5";
            case DONATE:
                return new BigNumber(cat.getPrice()).getFormatted() + " \uE03A";
            default:
                return NewYearI18n.CAT_CAT_MENU_REWARD_ONLY;
        }
    }

    private String acquisitionText(CatPayload.Cat cat) {
        String text = cat.getDescription();
        return text == null || text.isEmpty()
                ? NewYearI18n.CAT_CAT_MENU_COMPANION_HINT
                : text;
    }

    public void updateAction() {
        CatPayload.Cat cat = selected();

        boolean enabled = isOwnInventory()
                && cat != null
                && !manager.isBusy();

        String text = NewYearI18n.CAT_CAT_MENU_SELECT_CAT;

        if (manager.isBusy()) {
            text = NewYearI18n.COMMON_LOADING;
        } else if (cat != null) {
            if (cat.isOwned()) {
                text = cat.getId().equals(state.getEquippedCatId())
                        ? NewYearI18n.CAT_CAT_MENU_UNEQUIP
                        : NewYearI18n.CAT_CAT_MENU_EQUIP;
            } else {
                switch (cat.getSource()) {
                    case SNOWFLAKES:
                        text = SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_BUY_FOR, sourceText(cat));
                        break;
                    case DONATE:
                        text = SimulatorI18n.of(NewYearI18n.CAT_CAT_MENU_BUY_FOR, sourceText(cat));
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
                    cat.getId().equals(state.getEquippedCatId())
                            ? CatPayload.Action.UNEQUIP
                            : CatPayload.Action.EQUIP,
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
                            manager.request(
                                    CatPayload.Action.BUY,
                                    cat.getId(),
                                    cat.getPrice()
                            );
                        }
                    }
            );
        } else if (cat.getSource() == CatPayload.Source.DONATE) {
            DonateModal modal = donateModal;

            modal.setOnSuccessPurchase(() -> Enginex.getMinecraft().execute(manager::refresh));

            modal.load(cat.getProductId(), 1, false);
            modal.open();
        }
    }

    private void layout() {
        double width = getSizeX() > 0 ? getSizeX() : 760;
        double height = getSizeY() > 0 ? getSizeY() : 476;
        if (width == layoutWidth && height == layoutHeight) return;
        layoutWidth = width;
        layoutHeight = height;

        heading.setPos(new V3(0, 2));
        counter.setPos(new V3(0, 30));

        double tabWidth = (width - 8 * 4) / 5;
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).setSize(new V3(tabWidth, 32));
            tabs.get(i).setPos(new V3(i * (tabWidth + 8), 64));
        }

        double bodyHeight = Math.max(1, height - 112);
        double leftWidth = Math.floor((width - 16) * 0.61);
        double rightWidth = width - leftWidth - 16;
        collectionPanel.setPos(new V3(0, 112)).setSize(new V3(leftWidth, bodyHeight));
        detailPanel.setPos(new V3(leftWidth + 16, 112)).setSize(new V3(rightWidth, bodyHeight));
        scroll.setPos(new V3(10, 10));
        scroll.setSize(new V3(leftWidth - 20, Math.max(1, bodyHeight - 70)));
        status.setAutoSkip((leftWidth - 40) / (2 * 0.85));

        statHeading.setPos(new V3(10, bodyHeight - 52));
        double statButtonWidth = (leftWidth - 20 - 6 * (statButtons.size() - 1)) / statButtons.size();
        int statIndex = 0;
        for (Button button : statButtons.values()) {
            button.setPos(new V3(10 + statIndex * (statButtonWidth + 6), bodyHeight - 34));
            button.setSize(new V3(statButtonWidth, 24));
            statIndex++;
        }

        double cardWidth = (leftWidth - 20 - 14 - 20) / 3;
        for (Button card : cards.values()) {
            card.setSize(new V3(cardWidth, 144));
            card.getTextElement().setClientAutoSkip((cardWidth - 12) / 0.95);
        }

        double imageSize = Math.max(48, Math.min(144, Math.min(rightWidth - 32, bodyHeight * 0.38)));
        previewPanel.setPos(new V3(0, 16)).setSize(new V3(imageSize, imageSize));
        preview.setSize(new V3(imageSize - 8, imageSize - 8));
        double titleY = imageSize + 32;
        title.setPos(new V3(0, titleY));
        title.setClientAutoSkip(rightWidth - 24);
        source.setPos(new V3(0, titleY + 27));
        source.setClientAutoSkip((rightWidth - 32) / 0.85);

        double descriptionY = titleY + 54;
        double actionY = bodyHeight - 88;
        details.setPos(new V3(16, descriptionY));
        details.setSize(new V3(rightWidth - 32, Math.max(1, actionY - descriptionY - 10)));
        description.setAutoSkip(-1);
        description.setClientAutoSkip((rightWidth - 46) / (2.0 * 0.8));
        action.setPos(new V3(16, actionY)).setSize(new V3(rightWidth - 32, 36));
        resetPosition.setPos(new V3(16, bodyHeight - 42)).setSize(new V3(rightWidth - 32, 30));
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

        updateAction();
    }
}
