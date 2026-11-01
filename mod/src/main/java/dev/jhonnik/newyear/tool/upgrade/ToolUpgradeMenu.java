package dev.jhonnik.newyear.tool.upgrade;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.Wrapper;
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

import java.util.Objects;

public class ToolUpgradeMenu extends AbstractMenu {

    private static final V3 PANEL_SIZE = new V3(566, 552);
    private static final double INSET = 14;
    private static final double CONTENT_WIDTH = PANEL_SIZE.getX() - INSET * 2;
    private static final double SCROLL_BAR_WIDTH = 14;
    private static final double SCROLL_CONTENT_WIDTH = CONTENT_WIDTH - SCROLL_BAR_WIDTH;

    private static final V3 UPGRADES_SCROLL_SIZE = new V3(SCROLL_CONTENT_WIDTH, 90);
    private static final V3 REQUIREMENTS_SCROLL_SIZE = new V3(SCROLL_CONTENT_WIDTH, 120);
    private static final V3 OPTION_SIZE = new V3(SCROLL_CONTENT_WIDTH, 40);
    private static final V3 CONDITION_SIZE = new V3(SCROLL_CONTENT_WIDTH, 50);
    private static final V3 STATUS_SIZE = new V3(SCROLL_CONTENT_WIDTH, 34);

    private static final String COMPLETED_ICON = "\uE0EB";
    private static final String UNCOMPLETED_ICON = "\uE0EC";

    private final ResourceLayout balanceLayout;
    private final CompoundDisplay toolDisplay;
    private final Text toolNameText;
    private final Text toolDescriptionText;
    private final Text selectedLevelText;
    private final Text selectedValueText;

    private final VerticalScrollView<VerticalLayout> upgradesScroll;
    private final VerticalScrollView<VerticalLayout> requirementsScroll;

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
                .setScale(1.16);

        this.toolDescriptionText = new Text()
                .setScale(1)
                .setColor(NewYearMenuTheme.MUTED)
                .setClientAutoSkip(190);

        this.selectedLevelText = new Text("Уровень —")
                .setScale(1)
                .setColor(NewYearMenuTheme.TITLE);

        this.selectedValueText = new Text("Выберите улучшение")
                .setScale(1);

        VerticalLayout toolInfoLayout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(140, 0))
                .addChild(
                        toolNameText,
                        toolDescriptionText,
                        selectedLevelText,
                        selectedValueText
                );

        Container toolPreview = new Container()
                .setSize(new V3(CONTENT_WIDTH, 128))
                .addChild(
                        toolDisplay,
                        toolInfoLayout
                );

        toolInfoLayout.registerEvent(
                LayoutRescaleEvent.class,
                event -> toolPreview.setSizeY(Math.max(128, toolInfoLayout.getSizeY()))
        );

        Rectangle previewSeparator = createSeparator();

        this.upgradesScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(UPGRADES_SCROLL_SIZE);

        upgradesScroll.getLayout().setSpacing(8);

        Wrapper upgradesWrapper = new Wrapper(upgradesScroll);

        this.requirementsScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(REQUIREMENTS_SCROLL_SIZE);

        requirementsScroll.getLayout().setSpacing(10);

        Wrapper requirementsWrapper = new Wrapper(requirementsScroll);

        UIHintElement upgradesHint = new UIHintElement("upgrades", upgradesWrapper)
                .setText("@color@Нажмите §r\uE3FE @color@ЛКМ на улучшение, чтобы выбрать его")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        UIHintElement requirementsHint = new UIHintElement("requirements", requirementsWrapper)
                .setText("@color@Здесь показаны требования для выбранного улучшения. " + "Проверьте ресурсы и необходимые условия")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        this.upgradeButton = new Button("Выберите улучшение")
                .setSize(new V3(CONTENT_WIDTH, 38))
                .setButtonColor(NewYearMenuTheme.PRIMARY);

        upgradeButton.getTextElement().setScale(1.16);
        upgradeButton.setActiveInstant(false);

        upgradeButton.registerEvent(
                ButtonLeftActionEvent.class,
                event -> purchaseSelectedUpgrade()
        );

        UIHintElement purchaseHint = new UIHintElement("purchase", upgradeButton)
                .setText("@color@Когда требования выполнены, нажмите §r\uE3FE @color@ЛКМ, чтобы купить улучшение")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        VerticalLayout content = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(INSET, INSET))
                .addChild(
                        toolPreview,
                        previewSeparator,
                        getTitleElement("Улучшения", CONTENT_WIDTH),
                        upgradesHint,
                        getTitleElement("Требования", CONTENT_WIDTH),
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

    private static Rectangle createSeparator() {
        return new Rectangle()
                .setSize(new V3(CONTENT_WIDTH, 2))
                .setColor(NewYearMenuTheme.BORDER);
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
        return upgrade.getCurrentValue() + "  →  §a" + upgrade.getNextValue();
    }

    private static String getLevelTransition(ToolUpgradeView upgrade) {
        if (upgrade.isMaximumLevel()) {
            return "Уровень " + formatLevel(upgrade.getCurrentLevel()) + " · MAX";
        }
        return "Уровень " + formatLevel(upgrade.getCurrentLevel()) + " §b→§r " + formatLevel(upgrade.getNextLevel());
    }

    private static String formatLevel(int level) {
        return level <= 0 ? "0" : NumberUtils.toRoman(level);
    }

    private static String getProgressText(ToolUpgradeConditionView condition) {
        String value = condition.getProgressText();
        if (value == null || value.isEmpty()) {
            return "Нет данных";
        }
        return value;
    }

    private static String getProgressPercent(double progress) {
        int percent = (int) Math.round(clamp(progress) * 100);
        return percent + "%";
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
        requirementsScroll.clearChildren();

        selectedElement = null;
        selectedUpgrade = null;

        if (payload == null || payload.getTool() == null) {
            renderMissingTool();
            return;
        }

        balanceLayout.setResources(payload.getBalances());

        Tool tool = payload.getTool();

        toolNameText.setValue(tool.getDisplayName());
        toolDescriptionText.setValue(tool.getDescription() == null ? "" : tool.getDescription());

        renderTool(tool);

        Button elementToSelect = null;
        ToolUpgradeView upgradeToSelect = null;

        if (payload.getUpgrades() != null) {
            for (ToolUpgradeView upgrade : payload.getUpgrades()) {
                Button element = createUpgradeElement(upgrade);
                upgradesScroll.addChild(element);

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
        toolDescriptionText.setValue("");
        selectedLevelText.setValue("");
        selectedValueText.setValue("");

        upgradeButton.setText("Недоступно");
        upgradeButton.setActiveInstant(false);
    }

    private void renderNoUpgrades() {
        selectedLevelText.setValue("Уровень —");
        selectedValueText.setValue("Нет доступных улучшений");

        requirementsScroll.addChild(createStatusElement("Нет доступных улучшений", false));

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
                .setSize(OPTION_SIZE)
                .addChild(
                        nameText,
                        valueText
                );

        Button element = new Button()
                .setSize(OPTION_SIZE)
                .setButtonColor(AbstractMenu.SELECTABLE_BUTTON)
                .addChild(content);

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
        updateUpgradeButton(upgrade);
    }

    private void updateSelectedPreview(ToolUpgradeView upgrade) {
        selectedLevelText.setValue(getLevelTransition(upgrade));

        if (upgrade.isMaximumLevel()) {
            selectedValueText.setValue(upgrade.getDisplayName() + ": " + upgrade.getCurrentValue());
            return;
        }

        selectedValueText.setValue(upgrade.getDisplayName() + ": " + upgrade.getCurrentValue() + " §b→§r " + upgrade.getNextValue());
    }

    private void renderRequirements(ToolUpgradeView upgrade) {
        requirementsScroll.clearChildren();

        if (upgrade.isMaximumLevel()) {
            requirementsScroll.addChild(createStatusElement("Достигнут максимальный уровень", true));
            return;
        }

        if (upgrade.getConditions() == null || upgrade.getConditions().isEmpty()) {
            requirementsScroll.addChild(createStatusElement("Дополнительных требований нет", true));
            return;
        }

        for (ToolUpgradeConditionView condition : upgrade.getConditions()) {
            requirementsScroll.addChild(createConditionElement(condition));
        }
    }

    private Container createConditionElement(ToolUpgradeConditionView condition) {
        RequirementDescription description = condition.getDescription();
        boolean completed = condition.isCompleted();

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
                .setSize(new V3(CONDITION_SIZE.getX(), 16))
                .addChild(
                        nameText,
                        progressText
                );

        ProgressBar progressBar = new ProgressBar()
                .setSize(new V3(CONDITION_SIZE.getX(), 26))
                .setCarveSize(2)
                .setInset(2)
                .setText(getProgressPercent(condition.getProgress()));

        progressBar.getTextElement().setScale(1);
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
                .setSize(CONDITION_SIZE)
                .addChild(layout);

        String tooltip =
                description.getDisplayName() + "\n§7Прогресс §f" + condition.getProgressText() + "\n" + (completed
                        ? "§aТребование выполнено"
                        : "§cТребование не выполнено");

        NewYearTooltips.text(
                element,
                tooltip
        );

        return element;
    }

    private CarvedRectangle createStatusElement(String message, boolean completed) {
        Text text = new Text(getConditionIcon(completed) + " §r" + message)
                .setScale(1)
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);

        return new CarvedRectangle()
                .setSize(STATUS_SIZE)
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
