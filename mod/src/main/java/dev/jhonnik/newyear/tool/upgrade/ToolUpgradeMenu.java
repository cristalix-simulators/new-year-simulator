package dev.jhonnik.newyear.tool.upgrade;

import dev.matswuuu.simulator.requirement.RequirementData;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.xdark.clientapi.item.ItemStack;
import dev.xdark.clientapi.nbt.NBTTagCompound;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleConsumer;

public class ToolUpgradeMenu extends AbstractMenu {

    private static final V3 PANEL_SIZE = new V3(566, 552);
    private static final double INSET = 14;
    private static final double CONTENT_WIDTH = PANEL_SIZE.getX() - INSET * 2;
    private static final double SCROLL_BAR_WIDTH = 14;
    private static final double SCROLL_CONTENT_WIDTH = CONTENT_WIDTH - SCROLL_BAR_WIDTH;

    private static final double CONTENT_SPACING = 8;
    private static final double UPGRADE_BUTTON_HEIGHT = 38;

    private static final V3 UPGRADES_SCROLL_SIZE = new V3(SCROLL_CONTENT_WIDTH, 90);
    private static final V3 REQUIREMENTS_SCROLL_SIZE = new V3(SCROLL_CONTENT_WIDTH, 120);
    private static final double OPTION_HEIGHT = 40;
    private static final double CONDITION_HEIGHT = 50;
    private static final double STATUS_HEIGHT = 34;

    private static final String COMPLETED_ICON = "\uE0EB";
    private static final String UNCOMPLETED_ICON = "\uE0EC";

    private final ResourceLayout balanceLayout;
    private final CompoundDisplay toolDisplay;
    private final Text toolNameText;
    private final Text selectedLevelText;
    private final Text selectedValueText;

    private final VerticalScrollView<VerticalLayout> upgradesScroll;
    private final VerticalScrollView<VerticalLayout> requirementsScroll;
    private final Wrapper upgradesWrapper;
    private final Wrapper requirementsWrapper;
    private final List<DoubleConsumer> upgradeResizers = new ArrayList<>();
    private final List<DoubleConsumer> requirementResizers = new ArrayList<>();

    private final Container toolPreview;
    private final TitleElement upgradesTitle;
    private final TitleElement requirementsTitle;

    private final Button upgradeButton;

    private ToolUpgradeMenuPayload payload;
    private Button selectedElement;
    private ToolUpgradeView selectedUpgrade;

    public ToolUpgradeMenu() {
        this.balanceLayout = new ResourceLayout();

        this.toolDisplay = new CompoundDisplay()
                .setSize(new V3(112, 112))
                .setPos(new V3(8, 0))
                .setOriginAndAlign(Relative.LEFT);

        this.toolNameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.55)
                .setColor(NewYearMenuTheme.TITLE);

        this.selectedLevelText = new Text("Уровень —")
                .setScale(1);

        this.selectedValueText = new Text("Выберите улучшение")
                .setScale(1);

        VerticalLayout toolInfoLayout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(140, 0))
                .addChild(
                        toolNameText,
                        selectedLevelText,
                        selectedValueText
                );

        this.toolPreview = new Container()
                .setSize(new V3(CONTENT_WIDTH, 128))
                .addChild(
                        toolDisplay,
                        toolInfoLayout
                );

        toolInfoLayout.registerEvent(
                LayoutRescaleEvent.class,
                event -> {
                    toolPreview.setSizeY(Math.max(128, toolInfoLayout.getSizeY()));
                    updateScrollHeights();
                }
        );

        this.upgradesTitle = getTitleElement("Улучшения", CONTENT_WIDTH);
        this.requirementsTitle = getTitleElement("Требования", CONTENT_WIDTH);

        this.upgradesScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(UPGRADES_SCROLL_SIZE);

        upgradesScroll.setDisableBarOnInactive(true);
        upgradesScroll.getLayout().setSpacing(8);

        this.upgradesWrapper = new Wrapper(upgradesScroll);

        this.requirementsScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(REQUIREMENTS_SCROLL_SIZE);

        requirementsScroll.setDisableBarOnInactive(true);
        requirementsScroll.getLayout().setSpacing(10);

        this.requirementsWrapper = new Wrapper(requirementsScroll);

        UIHintElement upgradesHint = new UIHintElement("upgrades", upgradesWrapper)
                .setText("@color@Нажмите §r\uE3FE @color@ЛКМ на улучшение, чтобы выбрать его")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        UIHintElement requirementsHint = new UIHintElement("requirements", requirementsWrapper)
                .setText("@color@Здесь показаны требования для выбранного улучшения. " + "Проверьте ресурсы и необходимые условия")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        this.upgradeButton = new Button("Выберите улучшение")
                .setSize(new V3(CONTENT_WIDTH, UPGRADE_BUTTON_HEIGHT))
                .setButtonColor(NewYearMenuTheme.PRIMARY);

        upgradeButton.setActiveInstant(false);
        upgradeButton.registerEvent(
                ButtonLeftActionEvent.class,
                event -> purchaseSelectedUpgrade()
        );

        UIHintElement purchaseHint = new UIHintElement("purchase", upgradeButton)
                .setText("@color@Когда требования выполнены, нажмите §r\uE3FE @color@ЛКМ, чтобы купить улучшение")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        VerticalLayout content = new VerticalLayout()
                .setSpacing(CONTENT_SPACING)
                .setPos(new V3(INSET, INSET))
                .addChild(
                        toolPreview,
                        upgradesTitle,
                        upgradesHint,
                        requirementsTitle,
                        requirementsHint
                );

        purchaseHint
                .setOverrideOrigin(Relative.BOTTOM)
                .setOverrideAlign(Relative.BOTTOM)
                .setPos(new V3(0, -INSET))
                .setOriginAndAlign(Relative.BOTTOM);

        CarvedRectangle panel = new CarvedRectangle()
                .setSize(PANEL_SIZE)
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(
                        content,
                        purchaseHint
                );

        getRootElement().addChild(panel);

        setHeader("Улучшение инструментов");

        balanceLayout
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        header.getBackgroundCarved().addChild(balanceLayout);

        TutorialSequence sequence = new TutorialSequence("new-year-tool-upgrade");
        sequence.addHint(upgradesHint, requirementsHint, purchaseHint);
        NewYearTooltips.item(toolNameText, () -> payload == null ? null : payload.getTool());
        NewYearTooltips.item(toolDisplay, () -> payload == null ? null : payload.getTool());
        NewYearTooltips.text(upgradeButton, this::getUpgradeTooltip);
        addTutorialSequence(sequence);
        setInfoSequence(sequence);
    }

    private static void removeEnchantmentGlint(ItemStack item) {
        NBTTagCompound tag = item.getTagCompound();
        if (tag != null) {
            tag.remove("ench");
        }
    }

    private static String getUpgradeValueText(ToolUpgradeView upgrade) {
        if (upgrade.isMaximumLevel()) {
            return upgrade.getCurrentValue() + " · MAX";
        }
        return upgrade.getCurrentValue() + "  \uE430  §a" + upgrade.getNextValue();
    }

    private static String getLevelTransition(ToolUpgradeView upgrade) {
        if (upgrade.isMaximumLevel()) {
            return "Уровень " + formatLevel(upgrade.getCurrentLevel()) + " · MAX";
        }
        return "Уровень " + formatLevel(upgrade.getCurrentLevel()) + " §b§r " + formatLevel(upgrade.getNextLevel());
    }

    private static String formatLevel(int level) {
        return level <= 0 ? "0" : NumberUtils.toRoman(level);
    }

    private static String getProgressText(RequirementData condition) {
        String value = condition.getProgressText();
        if (value == null || value.isEmpty()) {
            return "Нет данных";
        }
        return value;
    }

    private static Color getProgressColor(boolean completed) {
        return completed ? Palette.GREEN : Palette.BLUE;
    }

    private static String getConditionIcon(boolean completed) {
        return completed ? "§a" + COMPLETED_ICON : "§c" + UNCOMPLETED_ICON;
    }

    private static double clamp(double progress) {
        return Math.max(0.0, Math.min(1.0, progress));
    }

    public void setPayload(ToolUpgradeMenuPayload payload) {
        setPayload(payload, null);
    }

    public void setPayload(ToolUpgradeMenuPayload payload, String selectedUpgradeId) {
        this.payload = payload;

        upgradesScroll.clearChildren();
        upgradeResizers.clear();
        clearRequirements();

        selectedElement = null;
        selectedUpgrade = null;

        if (payload == null || payload.getTool() == null) {
            renderMissingTool();
            return;
        }

        balanceLayout.setResources(payload.getBalances());

        Tool tool = payload.getTool();

        toolNameText.setValue(tool.getDisplayName());

        renderTool(tool);

        Button elementToSelect = null;
        ToolUpgradeView upgradeToSelect = null;

        if (payload.getUpgrades() != null) {
            for (ToolUpgradeView upgrade : payload.getUpgrades()) {
                Button element = createUpgradeElement(upgrade);

                if (Objects.equals(upgrade.getId(), selectedUpgradeId)) {
                    elementToSelect = element;
                    upgradeToSelect = upgrade;
                }
            }
        }

        if (elementToSelect == null && upgradesScroll.getChildCount() > 0) {
            elementToSelect = (Button) upgradesScroll.getChild(0);
            upgradeToSelect = payload.getUpgrades().get(0);
        }

        if (elementToSelect != null && upgradeToSelect != null) {
            select(elementToSelect, upgradeToSelect);
        } else {
            renderNoUpgrades();
        }
    }

    private void renderMissingTool() {
        toolDisplay.reset();
        toolNameText.setValue("Инструмент не найден");
        selectedLevelText.setValue("");
        selectedValueText.setValue("");
        updateScrollHeights();

        upgradeButton.setText("Недоступно");
        upgradeButton.setActiveInstant(false);
    }

    private void renderNoUpgrades() {
        selectedLevelText.setValue("Уровень —");
        selectedValueText.setValue("Нет доступных улучшений");

        addStatusElement("Нет доступных улучшений", false);
        updateScrollHeights();

        upgradeButton.setText("Нет доступных улучшений");
        upgradeButton.setButtonColorInstant(NewYearMenuTheme.NEUTRAL);
        upgradeButton.setActiveInstant(false);
    }

    private void renderTool(Tool tool) {
        toolDisplay.reset();

        if (!(tool.getDisplay() instanceof ItemDisplay)) {
            toolDisplay.apply(tool);
            return;
        }

        ItemDisplay itemDisplay = (ItemDisplay) tool.getDisplay();
        ItemStack source = itemDisplay.getItem();

        if (source == null) {
            toolDisplay.apply(tool);
            return;
        }

        ItemStack item = source.copy();
        removeEnchantmentGlint(item);
        toolDisplay.setItem(item);
    }

    private Button createUpgradeElement(ToolUpgradeView upgrade) {
        Text nameText = new Text(upgrade.getDisplayName())
                .setScale(1)
                .setPos(new V3(12, 0))
                .setOriginAndAlign(Relative.LEFT);

        Text valueText = new Text(getUpgradeValueText(upgrade))
                .setScale(1)
                .setColor(upgrade.isMaximumLevel() ? Palette.GREEN : NewYearMenuTheme.MUTED)
                .setPos(new V3(-12, 0))
                .setOriginAndAlign(Relative.RIGHT);

        Container content = new Container()
                .setSize(new V3(SCROLL_CONTENT_WIDTH, OPTION_HEIGHT))
                .addChild(
                        nameText,
                        valueText
                );

        Button element = new Button()
                .setSize(new V3(SCROLL_CONTENT_WIDTH, OPTION_HEIGHT))
                .setButtonColor(AbstractMenu.SELECTABLE_BUTTON)
                .addChild(content);

        upgradesScroll.addChild(element);
        upgradeResizers.add(width -> {
            element.setSizeX(width);
            content.setSizeX(width);
        });

        NewYearTooltips.text(
                element,
                upgrade.getDisplayName() + "\n§7" + (upgrade.getDescription() == null ? "" : upgrade.getDescription())
        );

        element.registerEvent(
                ButtonLeftActionEvent.class,
                event -> select(element, upgrade)
        );

        return element;
    }

    private void select(Button element, ToolUpgradeView upgrade) {
        if (selectedElement == element) {
            return;
        }

        if (selectedElement != null) {
            selectedElement.setActiveInstant(true);
        }

        selectedElement = element;
        selectedUpgrade = upgrade;

        selectedElement.setActiveInstant(false);

        updateSelectedPreview(upgrade);
        renderRequirements(upgrade);
        updateScrollHeights();
        updateUpgradeButton(upgrade);
    }

    private double getAvailableScrollsHeight() {
        double fixedContentHeight = toolPreview.getSizeY()
                + upgradesTitle.getSizeY()
                + requirementsTitle.getSizeY()
                + CONTENT_SPACING * 4;
        return PANEL_SIZE.getY() - INSET * 2 - fixedContentHeight - CONTENT_SPACING - UPGRADE_BUTTON_HEIGHT;
    }

    private void updateScrollHeights() {
        // The tool preview can rescale while the constructor is still building the scrolls
        if (upgradesWrapper == null || requirementsWrapper == null) {
            return;
        }

        double upgradesContentHeight = upgradesScroll.getLayout().getSizeY();
        double requirementsContentHeight = requirementsScroll.getLayout().getSizeY();
        double available = Math.max(0, getAvailableScrollsHeight());
        double half = available / 2;

        double upgradesHeight = upgradesContentHeight;
        double requirementsHeight = requirementsContentHeight;

        if (upgradesContentHeight + requirementsContentHeight > available) {
            if (upgradesContentHeight <= half) {
                requirementsHeight = available - upgradesContentHeight;
            } else if (requirementsContentHeight <= half) {
                upgradesHeight = available - requirementsContentHeight;
            } else {
                upgradesHeight = half;
                requirementsHeight = half;
            }
        }

        resizeScroll(upgradesScroll, upgradesWrapper, upgradeResizers, upgradesContentHeight, upgradesHeight);
        resizeScroll(requirementsScroll, requirementsWrapper, requirementResizers, requirementsContentHeight, requirementsHeight);
    }

    private static void resizeScroll(
            VerticalScrollView<VerticalLayout> scroll,
            Wrapper wrapper,
            List<DoubleConsumer> resizers,
            double contentHeight,
            double height
    ) {
        double width = contentHeight > height ? SCROLL_CONTENT_WIDTH : CONTENT_WIDTH;

        for (DoubleConsumer resizer : resizers) {
            resizer.accept(width);
        }

        scroll.setSize(new V3(width, height));
        wrapper.setSizeY(height);
    }

    private void clearRequirements() {
        requirementsScroll.clearChildren();
        requirementResizers.clear();
    }

    private void addStatusElement(String message, boolean completed) {
        CarvedRectangle element = createStatusElement(message, completed);
        requirementsScroll.addChild(element);
        requirementResizers.add(element::setSizeX);
    }

    private void updateSelectedPreview(ToolUpgradeView upgrade) {
        selectedLevelText.setValue(getLevelTransition(upgrade));

        if (upgrade.isMaximumLevel()) {
            selectedValueText.setValue(upgrade.getDisplayName() + ": " + upgrade.getCurrentValue());
            return;
        }

        selectedValueText.setValue(upgrade.getDisplayName() + ": " + upgrade.getCurrentValue() + " §b§r " + upgrade.getNextValue());
    }

    private void renderRequirements(ToolUpgradeView upgrade) {
        clearRequirements();

        if (upgrade.isMaximumLevel()) {
            addStatusElement("Достигнут максимальный уровень", true);
            return;
        }

        if (upgrade.getConditions() == null || upgrade.getConditions().isEmpty()) {
            addStatusElement("Дополнительных требований нет", true);
            return;
        }

        for (RequirementData condition : upgrade.getConditions()) {
            addConditionElement(condition);
        }
    }

    private void addConditionElement(RequirementData condition) {
        RequirementDescription description = condition.getDescription();
        boolean completed = condition.getProgress() >= 1.0;

        Text nameText = new Text(getConditionIcon(completed) + " §r" + description.getDisplayName())
                .setScale(1)
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.LEFT);

        Text progressText = new Text(getProgressText(condition))
                .setScale(1)
                .setColor(completed ? Palette.GREEN : NewYearMenuTheme.MUTED)
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.RIGHT);

        Container textRow = new Container()
                .setSize(new V3(SCROLL_CONTENT_WIDTH, 16))
                .addChild(
                        nameText,
                        progressText
                );

        ProgressBar progressBar = new ProgressBar()
                .setSize(new V3(SCROLL_CONTENT_WIDTH, 26))
                .setCarveSize(2)
                .setInset(2)
                .setText(NumberUtils.formatPercent(condition.getProgress()) + "%");

        progressBar.setColor(NewYearMenuTheme.CARD);
        progressBar.getBar().setColor(getProgressColor(completed));
        progressBar.setProgressInstant(clamp(condition.getProgress()));

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(8)
                .addChild(
                        textRow,
                        progressBar
                );

        Container element = new Container()
                .setSize(new V3(SCROLL_CONTENT_WIDTH, CONDITION_HEIGHT))
                .addChild(layout);

        String tooltip =
                description.getDisplayName() + "\n§7Прогресс §f" + condition.getProgressText() + "\n" + (completed
                        ? "§aТребование выполнено"
                        : "§cТребование не выполнено");

        NewYearTooltips.text(
                element,
                tooltip
        );

        requirementsScroll.addChild(element);
        requirementResizers.add(width -> {
            element.setSizeX(width);
            textRow.setSizeX(width);
            progressBar.setSizeX(width);
        });
    }

    private CarvedRectangle createStatusElement(String message, boolean completed) {
        Text text = new Text(getConditionIcon(completed) + " §r" + message)
                .setScale(1)
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);

        return new CarvedRectangle()
                .setSize(new V3(SCROLL_CONTENT_WIDTH, STATUS_HEIGHT))
                .setCarveSize(2)
                .setColor(completed ? Palette.GREEN_62 : Palette.RED_62)
                .addChild(text);
    }

    private void updateUpgradeButton(ToolUpgradeView upgrade) {
        if (upgrade.isMaximumLevel()) {
            upgradeButton.setText("Максимальный уровень");
            upgradeButton.setButtonColorInstant(NewYearMenuTheme.NEUTRAL);
            upgradeButton.setActiveInstant(false);
            return;
        }

        upgradeButton.setButtonColorInstant(NewYearMenuTheme.PRIMARY);

        if (!upgrade.isPurchasable()) {
            upgradeButton.setText("Не выполнены требования");
            upgradeButton.setActiveInstant(false);
            return;
        }

        upgradeButton.setText("Улучшить до " + formatLevel(upgrade.getNextLevel()));
        upgradeButton.setActiveInstant(true);
    }

    private void purchaseSelectedUpgrade() {
        if (payload == null || payload.getTool() == null || selectedUpgrade == null) {
            return;
        }

        if (!selectedUpgrade.isPurchasable() || selectedUpgrade.isMaximumLevel()) {
            return;
        }

        upgradeButton.setActiveInstant(false);
        upgradeButton.setText("Улучшаем...");

        MessageService.get().sendJson(
                NewYearChannel.BUY_TOOL_UPGRADE,
                new BuyToolUpgradePayload(
                        payload.getTool().getName(),
                        selectedUpgrade.getId()
                )
        );
    }

    private String getUpgradeTooltip() {
        if (payload == null || payload.getTool() == null) {
            return "Инструмент не найден";
        }
        if (selectedUpgrade == null) {
            return "Нет доступных улучшений";
        }
        if (selectedUpgrade.isMaximumLevel()) {
            return "Максимальный уровень\n§7Это улучшение больше нельзя повысить.";
        }
        if (!selectedUpgrade.isPurchasable()) {
            return "Улучшение недоступно\n§7Выполните требования, перечисленные выше.";
        }
        return "Улучшить инструмент\n§7Повысить выбранную характеристику.";
    }

    public String getSelectedUpgradeId() {
        return selectedUpgrade == null ? null : selectedUpgrade.getId();
    }

    public double getScrollProgress() {
        return upgradesScroll.getScrollProgress();
    }

    public void setScrollProgress(double progress) {
        upgradesScroll.setScrollProgress(progress);
    }

    public boolean isShowingTool(String toolName) {
        return payload != null && payload.getTool() != null && Objects.equals(payload.getTool().getName(), toolName);
    }
}
