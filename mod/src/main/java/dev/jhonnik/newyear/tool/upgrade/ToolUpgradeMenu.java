package dev.jhonnik.newyear.tool.upgrade;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.tool.Tool;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.xdark.clientapi.item.ItemStack;
import dev.xdark.clientapi.nbt.NBTTagCompound;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Collections;
import java.util.Objects;

public class ToolUpgradeMenu extends AbstractMenu {

    private static final V3 PANEL_SIZE = new V3(566, 552);
    private static final double INSET = 14;
    private static final double CONTENT_WIDTH = PANEL_SIZE.getX() - INSET * 2;
    private static final double SCROLL_BAR_WIDTH = 14;
    private static final double SCROLL_CONTENT_WIDTH = CONTENT_WIDTH - SCROLL_BAR_WIDTH;

    private static final V3 UPGRADES_SCROLL_SIZE = new V3(SCROLL_CONTENT_WIDTH, 90);
    private static final V3 REQUIREMENTS_SCROLL_SIZE = new V3(SCROLL_CONTENT_WIDTH, 120);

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

    @Getter
    private ToolUpgradeOptionElement selectedElement;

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
                .setColor(MinecraftColor.MINECRAFT_7)
                .setClientAutoSkip(190);

        this.selectedLevelText = new Text("Уровень —")
                .setScale(1)
                .setColor(Palette.BLUE_LIGHT);

        this.selectedValueText = new Text("Выберите улучшение")
                .setScale(1);

        VerticalLayout toolInfoLayout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(140, 0))
                .addChild(toolNameText, toolDescriptionText, selectedLevelText, selectedValueText);

        Container toolPreview = new Container()
                .setSize(new V3(CONTENT_WIDTH, 128))
                .addChild(toolDisplay, toolInfoLayout);

        toolInfoLayout.registerEvent(
                LayoutRescaleEvent.class,
                event -> toolPreview.setSizeY(Math.max(128, toolInfoLayout.getSizeY()))
        );

        Rectangle previewSeparator = createSeparator();

        this.upgradesScroll = new VerticalScrollView<>(VerticalLayout.class).setSize(UPGRADES_SCROLL_SIZE);
        upgradesScroll.getLayout().setSpacing(8);
        upgradesScroll.getBar().setColor(Palette.GREY_DARK_62);
        upgradesScroll.getHandle().setColor(Palette.GREY_62);

        Wrapper upgradesWrapper = new Wrapper(upgradesScroll);

        this.requirementsScroll = new VerticalScrollView<>(VerticalLayout.class).setSize(REQUIREMENTS_SCROLL_SIZE);
        requirementsScroll.getLayout().setSpacing(10);
        requirementsScroll.getBar().setColor(Palette.GREY_DARK_62);
        requirementsScroll.getHandle().setColor(Palette.GREY_62);

        Wrapper requirementsWrapper = new Wrapper(requirementsScroll);

        this.upgradeButton = new Button("Выберите улучшение")
                .setSize(new V3(CONTENT_WIDTH, 38))
                .setButtonColor(ButtonColor.BLUE);

        upgradeButton.getTextElement().setScale(1.16);
        upgradeButton.setActiveInstant(false);

        upgradeButton.registerEvent(
                ButtonLeftActionEvent.class,
                event -> purchaseSelectedUpgrade()
        );

        VerticalLayout content = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(INSET, INSET))
                .addChild(
                        toolPreview,
                        previewSeparator,
                        getTitleElement("Улучшения", CONTENT_WIDTH),
                        upgradesWrapper,
                        getTitleElement("Требования", CONTENT_WIDTH),
                        requirementsWrapper
                );

        upgradeButton
                .setSize(new V3(CONTENT_WIDTH, 38))
                .setPos(new V3(0, -INSET))
                .setOriginAndAlign(Relative.BOTTOM);

        CarvedRectangle panel = new CarvedRectangle()
                .setSize(PANEL_SIZE)
                .setCarveSize(2)
                .setColor(BACKGROUND_COLOR)
                .setOutlineColor(Palette.getOutlineColor(BACKGROUND_COLOR))
                .addChild(content, upgradeButton);

        getRootElement().addChild(panel);

        setHeader("Улучшение инструментов");

        balanceLayout
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        header.getBackgroundCarved().addChild(balanceLayout);
    }

    private static Rectangle createSeparator() {
        return new Rectangle()
                .setSize(new V3(CONTENT_WIDTH, 2))
                .setColor(Palette.GRAY_28);
    }

    public void setPayload(ToolUpgradeMenuPayload payload) {
        setPayload(payload, null);
    }

    public void setPayload(ToolUpgradeMenuPayload payload, String selectedUpgradeId) {
        this.payload = payload;

        upgradesScroll.clearChildren();
        requirementsScroll.clearChildren();

        selectedElement = null;

        if (payload == null || payload.getTool() == null) {
            renderMissingTool();
            return;
        }

        balanceLayout.setResources(payload.getBalances());

        Tool tool = payload.getTool();
        toolNameText.setValue(tool.getDisplayName());
        toolDescriptionText.setValue(tool.getDescription() == null ? "" : tool.getDescription());

        renderTool(tool);

        ToolUpgradeOptionElement elementToSelect = null;

        if (payload.getUpgrades() != null) {
            for (ToolUpgradeView upgrade : payload.getUpgrades()) {
                ToolUpgradeOptionElement element = createUpgradeElement(upgrade);
                upgradesScroll.addChild(element);

                if (Objects.equals(upgrade.getId(), selectedUpgradeId)) {
                    elementToSelect = element;
                }
            }
        }

        if (elementToSelect == null && upgradesScroll.getChildCount() > 0) {
            elementToSelect = (ToolUpgradeOptionElement) upgradesScroll.getChild(0);
        }

        if (elementToSelect != null) {
            select(elementToSelect);
        } else {
            selectedLevelText.setValue("Уровень —");
            selectedValueText.setValue("Нет доступных улучшений");
            upgradeButton.setText("Нет доступных улучшений");
            upgradeButton.setActiveInstant(false);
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

    private static void removeEnchantmentGlint(ItemStack item) {
        NBTTagCompound tag = item.getTagCompound();
        if (tag != null) {
            tag.remove("ench");
        }
    }

    private ToolUpgradeOptionElement createUpgradeElement(ToolUpgradeView upgrade) {
        ToolUpgradeOptionElement element = new ToolUpgradeOptionElement(upgrade);
        element.registerEvent(ButtonLeftActionEvent.class, event -> select(element));
        return element;
    }

    private void select(ToolUpgradeOptionElement element) {
        if (selectedElement == element || payload == null) {
            return;
        }

        if (selectedElement != null) {
            selectedElement.setSelected(false);
        }

        selectedElement = element;
        selectedElement.setSelected(true);

        ToolUpgradeView upgrade = element.getUpgrade();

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

        selectedValueText.setValue(
                upgrade.getDisplayName() + ": " + upgrade.getCurrentValue() + " §b→§r " + upgrade.getNextValue()
        );
    }

    private void renderRequirements(ToolUpgradeView upgrade) {
        requirementsScroll.clearChildren();

        if (upgrade.isMaximumLevel()) {
            requirementsScroll.addChild(new ToolUpgradeStatusElement("Достигнут максимальный уровень", true));
            return;
        }

        if (upgrade.getConditions() == null || upgrade.getConditions().isEmpty()) {
            requirementsScroll.addChild(new ToolUpgradeStatusElement("Дополнительных требований нет", true));
            return;
        }

        for (ToolUpgradeConditionView condition : upgrade.getConditions()) {
            requirementsScroll.addChild(new ToolUpgradeConditionElement(condition));
        }
    }

    private void updateUpgradeButton(ToolUpgradeView upgrade) {
        if (upgrade.isMaximumLevel()) {
            upgradeButton.setText("Максимальный уровень");
            upgradeButton.setButtonColorInstant(ButtonColor.GRAY_62);
            upgradeButton.setActiveInstant(false);
            return;
        }

        upgradeButton.setButtonColorInstant(ButtonColor.BLUE);

        if (!upgrade.isPurchasable()) {
            upgradeButton.setText("Не выполнены требования");
            upgradeButton.setActiveInstant(false);
            return;
        }

        upgradeButton.setText("Улучшить до " + formatLevel(upgrade.getNextLevel()));
        upgradeButton.setActiveInstant(true);
    }

    private void purchaseSelectedUpgrade() {
        if (payload == null || payload.getTool() == null || selectedElement == null) {
            return;
        }

        ToolUpgradeView upgrade = selectedElement.getUpgrade();

        if (!upgrade.isPurchasable() || upgrade.isMaximumLevel()) {
            return;
        }

        upgradeButton.setActiveInstant(false);
        upgradeButton.setText("Улучшаем...");

        MessageService.get().sendJson(
                NewYearChannel.BUY_TOOL_UPGRADE,
                new BuyToolUpgradePayload(payload.getTool().getName(), upgrade.getId())
        );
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

    public String getSelectedUpgradeId() {
        return selectedElement == null ? null : selectedElement.getUpgrade().getId();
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